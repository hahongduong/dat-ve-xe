import React, { useEffect, useState } from 'react';
import { Text } from 'react-native';
import { C } from '../../components/theme';
import { Button, Card, Field, KV, Muted, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { getApiUrl, setApiUrl } from '../../lib/config';
import { ddmm, hhmm } from '../../lib/format';
import { resetRealtime } from '../../lib/realtime';
import type { Notification } from '../../lib/types';

const ROLE: Record<string, string> = { CUSTOMER: 'Khách hàng', OPERATOR: 'Nhà xe', DRIVER: 'Tài xế', ADMIN: 'Quản trị' };

export default function Account() {
  const { user, logout } = useAuth();
  const [server, setServer] = useState(getApiUrl());
  const [saved, setSaved] = useState(false);
  const [notes, setNotes] = useState<Notification[]>([]);
  useEffect(() => { api.notifications().then(setNotes).catch(() => {}); }, []);
  if (!user) return null;
  return (
    <Screen>
      <Card>
        <Title>{user.fullName}</Title>
        <KV k="Email" v={user.email} />
        <KV k="Điện thoại" v={user.phone ?? '-'} />
        <KV k="Vai trò" v={ROLE[user.role] ?? user.role} />
      </Card>
      <Card>
        <Title>Thông báo</Title>
        {notes.length === 0 && <Muted>Chưa có thông báo.</Muted>}
        {notes.slice(0, 10).map((n) => (
          <Text key={n.id} style={{ paddingVertical: 4, color: C.text }}>
            <Text style={{ color: C.muted }}>{hhmm(n.createdAt)} {ddmm(n.createdAt)} · </Text>{n.title}
          </Text>
        ))}
      </Card>
      <Card>
        <Field label="Máy chủ API" value={server} onChangeText={(v) => { setServer(v); setSaved(false); }} keyboardType="url" autoCorrect={false} />
        <Button title={saved ? 'Đã lưu ✓' : 'Lưu địa chỉ máy chủ'} kind="secondary"
          onPress={async () => { await setApiUrl(server); resetRealtime(); setSaved(true); }} />
      </Card>
      <Button title="Đăng xuất" kind="danger" onPress={logout} />
    </Screen>
  );
}
