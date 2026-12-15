import { Redirect } from 'expo-router';
import React, { useState } from 'react';
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, Text, View } from 'react-native';
import { C } from '../components/theme';
import { Button, Card, ErrorText, Field, Muted } from '../components/ui';
import { areaOf, HOME, useAuth } from '../lib/auth';
import { getApiUrl, setApiUrl } from '../lib/config';

const DEMO = [
  { email: 'khach@datvexe.vn', role: 'Khách hàng' },
  { email: 'nhaxe@datvexe.vn', role: 'Nhà xe' },
  { email: 'taixe@datvexe.vn', role: 'Tài xế' },
  { email: 'admin@datvexe.vn', role: 'Quản trị' },
];

export default function Login() {
  const { user, login, register } = useAuth();
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [email, setEmail] = useState('khach@datvexe.vn');
  const [password, setPassword] = useState('Demo@1234');
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [server, setServer] = useState(getApiUrl());
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  if (user) return <Redirect href={HOME[areaOf(user.role)]} />;

  const submit = async () => {
    setBusy(true); setError(null);
    try {
      if (server !== getApiUrl()) await setApiUrl(server);
      if (mode === 'login') await login(email.trim(), password);
      else await register({ email: email.trim(), password, fullName, phone });
    } catch (e) { setError((e as Error).message); } finally { setBusy(false); }
  };

  return (
    <KeyboardAvoidingView behavior={Platform.OS === 'ios' ? 'padding' : undefined} style={{ flex: 1, backgroundColor: C.primary }}>
      <ScrollView contentContainerStyle={{ padding: 20, paddingTop: 70, maxWidth: 480, width: '100%', alignSelf: 'center' }} keyboardShouldPersistTaps="handled">
        <Text style={{ fontSize: 34, fontWeight: '800', color: '#fff' }}>🚌 Đặt Vé Xe</Text>
        <Text style={{ color: C.primarySoft, marginBottom: 24, marginTop: 4 }}>Vé xe khách liên tỉnh · Xe ghép nội thành · Theo dõi xe trực tiếp</Text>
        <Card>
          <View style={{ flexDirection: 'row', marginBottom: 14 }}>
            {(['login', 'register'] as const).map((m) => (
              <Pressable key={m} onPress={() => setMode(m)} style={{ flex: 1, paddingVertical: 8, borderBottomWidth: 2,
                borderColor: mode === m ? C.primary : C.border }}>
                <Text style={{ textAlign: 'center', fontWeight: '700', color: mode === m ? C.primary : C.muted }}>
                  {m === 'login' ? 'Đăng nhập' : 'Đăng ký'}
                </Text>
              </Pressable>
            ))}
          </View>
          {mode === 'register' && <>
            <Field label="Họ tên" value={fullName} onChangeText={setFullName} autoCapitalize="words" />
            <Field label="Số điện thoại" value={phone} onChangeText={setPhone} keyboardType="phone-pad" />
          </>}
          <Field label="Email" value={email} onChangeText={setEmail} keyboardType="email-address" />
          <Field label="Mật khẩu" value={password} onChangeText={setPassword} secureTextEntry />
          <ErrorText error={error} />
          <Button title={mode === 'login' ? 'Đăng nhập' : 'Tạo tài khoản'} onPress={submit} loading={busy} />
          {mode === 'login' && <>
            <Muted style={{ marginTop: 16, marginBottom: 6 }}>Điền nhanh tài khoản demo (mật khẩu Demo@1234). Sau khi đăng nhập, hệ thống tự nhận đây là khách hàng, nhà xe, tài xế hay quản trị:</Muted>
            <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 8 }}>
              {DEMO.map((d) => (
                <Pressable key={d.email} onPress={() => { setEmail(d.email); setPassword('Demo@1234'); }}
                  style={{ backgroundColor: C.primarySoft, borderRadius: 99, paddingHorizontal: 10, paddingVertical: 5 }}>
                  <Text style={{ color: C.primaryDark, fontSize: 12, fontWeight: '600' }}>{d.role}</Text>
                </Pressable>
              ))}
            </View>
          </>}
        </Card>
        <Card>
          <Field label="Máy chủ API (điện thoại thật: http://<IP máy tính>:8000)" value={server} onChangeText={setServer}
            keyboardType="url" autoCorrect={false} />
        </Card>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}
