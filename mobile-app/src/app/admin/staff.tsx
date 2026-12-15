import React, { useState } from 'react';
import { Text } from 'react-native';
import { Chips, errMsg, STAFF_ROLE, useLoad } from '../../components/admin';
import { C } from '../../components/theme';
import { Badge, Button, Card, Empty, ErrorText, Field, Loading, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';

export default function Staff() {
  const list = useLoad(() => api.staff());
  const ops = useLoad(() => api.operators());
  const [f, setF] = useState({ email: '', password: '', fullName: '', phone: '' });
  const [role, setRole] = useState('OPERATOR');
  const [operatorId, setOperatorId] = useState<number | null>(null);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const set = (k: keyof typeof f) => (v: string) => setF((x) => ({ ...x, [k]: v }));
  const opName = (id: number | null) => (id == null ? '' : ops.data?.find((o) => o.id === id)?.name ?? `Nhà xe #${id}`);

  const save = async () => {
    if (!f.email.trim() || !f.fullName.trim()) return setFormError('Nhập email và họ tên');
    if (f.password.length < 8) return setFormError('Mật khẩu tối thiểu 8 ký tự');
    if (role !== 'ADMIN' && operatorId == null) return setFormError('Chọn nhà xe cho nhân viên / tài xế');
    setSaving(true); setFormError(null);
    try {
      await api.createStaff({ ...f, email: f.email.trim(), fullName: f.fullName.trim(), role,
        operatorId: role === 'ADMIN' ? null : operatorId });
      setF({ email: '', password: '', fullName: '', phone: '' }); await list.reload();
    } catch (e) { setFormError(errMsg(e)); } finally { setSaving(false); }
  };

  return (
    <Screen>
      <Card>
        <Title>Tạo tài khoản nhân viên</Title>
        <Chips label="Vai trò" value={role} onChange={setRole}
          options={Object.entries(STAFF_ROLE).map(([value, label]) => ({ value, label }))} />
        {role !== 'ADMIN' && (
          <Chips label="Nhà xe" value={operatorId} onChange={setOperatorId}
            options={(ops.data ?? []).map((o) => ({ value: o.id, label: o.name }))} />
        )}
        <Field label="Họ tên" value={f.fullName} onChangeText={set('fullName')} autoCapitalize="words" />
        <Field label="Email" value={f.email} onChangeText={set('email')} keyboardType="email-address" />
        <Field label="Số điện thoại" value={f.phone} onChangeText={set('phone')} keyboardType="phone-pad" />
        <Field label="Mật khẩu ban đầu" value={f.password} onChangeText={set('password')} secureTextEntry />
        <ErrorText error={formError} />
        <Button title="Tạo tài khoản" onPress={save} loading={saving} />
      </Card>

      <Title>Nhân viên ({list.data?.length ?? 0})</Title>
      <ErrorText error={list.error} />
      {list.loading && !list.data ? <Loading /> : list.data?.length === 0 ? <Empty text="Chưa có nhân viên." /> : null}
      {list.data?.map((u) => (
        <Card key={u.id}>
          <Row style={{ justifyContent: 'space-between' }}>
            <Text style={{ fontWeight: '700', color: C.text }}>{u.fullName}</Text>
            <Badge label={STAFF_ROLE[u.role] ?? u.role} color={u.role === 'ADMIN' ? C.danger : u.role === 'DRIVER' ? '#2563eb' : C.primary} />
          </Row>
          <Muted>{u.email}{u.phone ? ` · ${u.phone}` : ''}</Muted>
          {u.operatorId != null && <Muted>{opName(u.operatorId)}</Muted>}
        </Card>
      ))}
    </Screen>
  );
}
