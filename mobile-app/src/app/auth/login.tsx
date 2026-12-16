import { router, useLocalSearchParams } from 'expo-router';
import React, { useState } from 'react';
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { C, R } from '../../components/theme';
import { Button, Card, ErrorText, Field, Icon, Muted, Row, type IconName } from '../../components/ui';
import type { Portal } from '../../lib/api';
import { HOME, useAuth } from '../../lib/auth';
import { APP, APP_NAME, APP_ROLE } from '../../lib/variant';

const PORTALS: Record<Portal, { title: string; sub: string; color: string; icon: IconName; demo: string }> = {
  CUSTOMER: { title: 'Khách hàng', sub: 'Đặt xe ghép, xe tiện chuyến khu vực miền Bắc', color: C.primary, icon: 'person', demo: 'khach@datvexe.vn' },
  DRIVER: { title: 'Tài xế', sub: 'Xác nhận chạy, nhận khách, quản lý xe và lịch chạy', color: C.driver, icon: 'car-sport', demo: 'taixe@datvexe.vn' },
  ADMIN: { title: 'Quản trị', sub: 'Duyệt tài xế, giám sát vận hành, thống kê', color: C.admin, icon: 'shield-checkmark', demo: 'admin@datvexe.vn' },
};

/** Cong dang nhap rieng cho tung vai tro. Tai khoan sai cong bi tu choi (server kiem tra). */
export default function Login() {
  const params = useLocalSearchParams<{ portal?: string; next?: string }>();
  // Moi app chi dang nhap 1 vai tro (khach / tai xe / quan tri la 3 app rieng).
  const portal: Portal = APP_ROLE;
  const p = PORTALS[portal];
  const { login } = useAuth();
  const [id, setId] = useState('');
  const [pw, setPw] = useState('');
  const [show, setShow] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async () => {
    setError(null);
    if (!id.trim() || !pw) { setError('Nhập email / số điện thoại và mật khẩu'); return; }
    setBusy(true);
    try {
      const u = await login(id.trim(), pw, portal);
      router.replace((params.next as never) ?? HOME[u.role]);
    } catch (e) { setError((e as Error).message); } finally { setBusy(false); }
  };

  return (
    <SafeAreaView style={{ flex: 1, backgroundColor: p.color }}>
      <KeyboardAvoidingView behavior={Platform.OS === 'ios' ? 'padding' : undefined} style={{ flex: 1 }}>
        <ScrollView contentContainerStyle={{ flexGrow: 1, padding: 20, maxWidth: 480, width: '100%', alignSelf: 'center', justifyContent: 'center' }}
          keyboardShouldPersistTaps="handled">
          {APP === 'customer' && (
            <Pressable onPress={() => (router.canGoBack() ? router.back() : router.replace('/'))} style={{ position: 'absolute', top: 16, left: 16 }} hitSlop={10}>
              <Icon name="arrow-back" color="#fff" size={24} />
            </Pressable>
          )}
          <View style={{ alignItems: 'center', marginBottom: 22, marginTop: 40 }}>
            <View style={{ width: 64, height: 64, borderRadius: 20, backgroundColor: 'rgba(255,255,255,.18)', alignItems: 'center', justifyContent: 'center', marginBottom: 12 }}>
              <Icon name={p.icon} color="#fff" size={32} />
            </View>
            <Text style={{ color: '#fff', fontSize: 26, fontWeight: '800', marginTop: 4 }}>{APP_NAME}</Text>
            <Text style={{ color: '#fff', opacity: 0.85, marginTop: 4, textAlign: 'center' }}>{p.sub}</Text>
          </View>
          <Card style={{ padding: 20 }}>
            <Field label="Email hoặc số điện thoại" icon="person-outline" value={id} onChangeText={setId} placeholder="vd: 0912345678" keyboardType="email-address" />
            <Field label="Mật khẩu" icon="lock-closed-outline" value={pw} onChangeText={setPw} secureTextEntry={!show} placeholder="••••••••"
              onSubmitEditing={submit} right={<Pressable onPress={() => setShow(!show)} hitSlop={8}><Icon name={show ? 'eye-off-outline' : 'eye-outline'} color={C.muted} /></Pressable>} />
            <ErrorText error={error} />
            <Button title="Đăng nhập" onPress={submit} loading={busy} style={{ backgroundColor: p.color, borderColor: p.color }} />
            {portal === 'CUSTOMER' && (
              <Row style={{ justifyContent: 'center', marginTop: 14, gap: 4 }}>
                <Muted>Chưa có tài khoản?</Muted>
                <Pressable onPress={() => router.push('/auth/register')}><Text style={{ color: C.primary, fontWeight: '700' }}>Đăng ký</Text></Pressable>
              </Row>
            )}
            {portal === 'DRIVER' && (
              <Row style={{ justifyContent: 'center', marginTop: 14, gap: 4 }}>
                <Muted>Muốn chạy xe cùng chúng tôi?</Muted>
                <Pressable onPress={() => router.push('/auth/driver-register')}><Text style={{ color: C.driver, fontWeight: '700' }}>Đăng ký tài xế</Text></Pressable>
              </Row>
            )}
            {portal === 'ADMIN' && <Muted style={{ textAlign: 'center', marginTop: 14 }}>Tài khoản quản trị do hệ thống cấp, không đăng ký trực tuyến.</Muted>}
          </Card>
          <View style={{ backgroundColor: 'rgba(255,255,255,.14)', borderRadius: R.md, padding: 12, marginTop: 4 }}>
            <Text style={{ color: '#fff', fontSize: 12.5 }}>Tài khoản dùng thử: {p.demo} · mật khẩu Demo@1234</Text>
          </View>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
