import { router } from 'expo-router';
import React, { useState } from 'react';
import { Text, View } from 'react-native';
import { useAuth } from '../lib/auth';
import { getApiUrl, setApiUrl } from '../lib/config';
import { dateTime, initials } from '../lib/format';
import { C } from './theme';
import { Avatar, Badge, Button, Card, Field, KV, Muted, Row, Screen, Title } from './ui';

const ROLE: Record<string, [string, string]> = { CUSTOMER: ['Khách hàng', C.primary], DRIVER: ['Tài xế', C.driver], ADMIN: ['Quản trị viên', C.admin] };
const STATUS: Record<string, [string, string]> = { ACTIVE: ['Đang hoạt động', C.ok], PENDING: ['Chờ duyệt hồ sơ', C.warn], LOCKED: ['Đã khóa', C.danger], REJECTED: ['Bị từ chối', C.danger] };

export function AccountView({ children }: { children?: React.ReactNode }) {
  const { user, logout } = useAuth();
  const [url, setUrl] = useState(getApiUrl());
  const [saved, setSaved] = useState(false);
  if (!user) {
    return (
      <Screen>
        <Card style={{ alignItems: 'center', paddingVertical: 28 }}>
          <Avatar text="?" size={64} />
          <Text style={{ fontSize: 17, fontWeight: '800', marginTop: 12, color: C.text }}>Bạn chưa đăng nhập</Text>
          <Muted style={{ marginBottom: 14 }}>Đăng nhập để đặt chỗ và theo dõi chuyến đi</Muted>
          <Button title="Đăng nhập khách hàng" onPress={() => router.push({ pathname: '/auth/login', params: { portal: 'CUSTOMER' } })} style={{ alignSelf: 'stretch' }} />
          <Button title="Đăng ký tài khoản" kind="secondary" onPress={() => router.push('/auth/register')} style={{ alignSelf: 'stretch', marginTop: 8 }} />
        </Card>
        <Card>
          <Title>Bạn là tài xế?</Title>
          <Muted>Tải ứng dụng riêng "Xe Ghép Tài Xế" trên CH Play / App Store để đăng ký chạy xe ghép: tự chọn tuyến và lịch chạy, nhận khách đặt trước và khách gọi xe theo yêu cầu.</Muted>
        </Card>
        <ServerCard url={url} setUrl={setUrl} saved={saved} setSaved={setSaved} />
      </Screen>
    );
  }
  const [roleLabel, color] = ROLE[user.role];
  const [stLabel, stColor] = STATUS[user.status] ?? [user.status, C.muted];
  return (
    <Screen>
      <Card>
        <Row style={{ gap: 14 }}>
          <Avatar text={initials(user.fullName)} size={56} color={color} />
          <View style={{ flex: 1 }}>
            <Text style={{ fontSize: 18, fontWeight: '800', color: C.text }}>{user.fullName}</Text>
            <Muted>{user.email}</Muted>
            <Row style={{ gap: 6, marginTop: 6 }}><Badge label={roleLabel} color={color} /><Badge label={stLabel} color={stColor} /></Row>
          </View>
        </Row>
        <View style={{ marginTop: 12 }}>
          <KV k="Số điện thoại" v={user.phone ?? '-'} />
          {user.lastLoginAt && <KV k="Đăng nhập gần nhất" v={dateTime(user.lastLoginAt)} />}
          {user.statusNote ? <KV k="Ghi chú" v={user.statusNote} /> : null}
        </View>
      </Card>
      {children}
      <ServerCard url={url} setUrl={setUrl} saved={saved} setSaved={setSaved} />
      <Button title="Đăng xuất" kind="ghost" icon="log-out-outline" onPress={async () => { await logout(); router.replace('/'); }} />
    </Screen>
  );
}

function ServerCard({ url, setUrl, saved, setSaved }: { url: string; setUrl: (s: string) => void; saved: boolean; setSaved: (b: boolean) => void }) {
  return (
    <Card>
      <Title>Máy chủ</Title>
      <Field value={url} onChangeText={(v) => { setUrl(v); setSaved(false); }} icon="server-outline" hint="Điện thoại thật: dùng IP LAN của máy chạy backend, vd http://192.168.1.10:8000" />
      <Button small kind="secondary" title={saved ? 'Đã lưu' : 'Lưu địa chỉ'} onPress={async () => { await setApiUrl(url); setSaved(true); }} />
    </Card>
  );
}
