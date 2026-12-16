import { router } from 'expo-router';
import React, { useState } from 'react';
import { Pressable, Text } from 'react-native';
import { C } from '../../components/theme';
import { Button, Card, Check, ErrorText, Field, Muted, Notice, Row, Screen } from '../../components/ui';
import { ApiError } from '../../lib/api';
import { useAuth } from '../../lib/auth';

export default function Register() {
  const { register } = useAuth();
  const [f, setF] = useState({ fullName: '', phone: '', email: '', password: '', confirm: '' });
  const [agree, setAgree] = useState(false);
  const [errs, setErrs] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const set = (k: keyof typeof f) => (v: string) => setF({ ...f, [k]: v });

  const submit = async () => {
    const e: Record<string, string> = {};
    if (f.fullName.trim().length < 2) e.fullName = 'Nhập họ tên';
    if (!/^(0|\+84)\d{9}$/.test(f.phone.replace(/\s/g, ''))) e.phone = 'Số điện thoại 10 số, vd 0912345678';
    if (!/^\S+@\S+\.\S+$/.test(f.email)) e.email = 'Email không hợp lệ';
    if (f.password.length < 8) e.password = 'Mật khẩu tối thiểu 8 ký tự';
    if (f.confirm !== f.password) e.confirm = 'Mật khẩu nhập lại không khớp';
    if (!agree) e.agree = 'Cần đồng ý điều khoản';
    setErrs(e); setError(null);
    if (Object.keys(e).length) return;
    setBusy(true);
    try {
      await register({ fullName: f.fullName.trim(), phone: f.phone.replace(/\s/g, ''), email: f.email.trim(), password: f.password });
      router.replace('/');
    } catch (x) { setError((x as Error).message); if (x instanceof ApiError) setErrs(x.fields); } finally { setBusy(false); }
  };

  return (
    <Screen>
      <Card>
        <Field label="Họ và tên" icon="person-outline" value={f.fullName} onChangeText={set('fullName')} autoCapitalize="words" error={errs.fullName} placeholder="Nguyễn Văn A" />
        <Field label="Số điện thoại" icon="call-outline" value={f.phone} onChangeText={set('phone')} keyboardType="phone-pad" error={errs.phone}
          hint="Tài xế sẽ gọi số này khi đến đón" placeholder="0912345678" />
        <Field label="Email" icon="mail-outline" value={f.email} onChangeText={set('email')} keyboardType="email-address" error={errs.email} placeholder="ban@email.com" />
        <Field label="Mật khẩu" icon="lock-closed-outline" value={f.password} onChangeText={set('password')} secureTextEntry error={errs.password} />
        <Field label="Nhập lại mật khẩu" icon="lock-closed-outline" value={f.confirm} onChangeText={set('confirm')} secureTextEntry error={errs.confirm} />
        <Check checked={agree} onPress={() => setAgree(!agree)} label="Tôi đồng ý với điều khoản sử dụng và chính sách hủy chỗ (hủy trước giờ xuất phát 1 tiếng; hủy quá nhiều lần sẽ bị tạm khóa đặt chỗ)." />
        {errs.agree ? <Text style={{ color: C.danger, fontSize: 12.5 }}>{errs.agree}</Text> : null}
        <ErrorText error={error} />
        <Button title="Tạo tài khoản" onPress={submit} loading={busy} style={{ marginTop: 8 }} />
      </Card>
      <Notice text="Đây là cổng dành cho khách đặt xe. Tài xế đăng ký ở cổng tài xế (cần GPLX và giấy tờ xe)." />
      <Row style={{ justifyContent: 'center', gap: 4 }}>
        <Muted>Đã có tài khoản?</Muted>
        <Pressable onPress={() => router.replace({ pathname: '/auth/login', params: { portal: 'CUSTOMER' } })}><Text style={{ color: C.primary, fontWeight: '700' }}>Đăng nhập</Text></Pressable>
      </Row>
    </Screen>
  );
}
