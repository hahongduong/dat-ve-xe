import React, { useState } from 'react';
import { Text } from 'react-native';
import { Chips, errMsg, useLoad } from '../../components/admin';
import { C } from '../../components/theme';
import { Button, Card, Empty, ErrorText, Field, Loading, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { useAuth } from '../../lib/auth';

const TYPES = ['Giường nằm 34 chỗ', 'Giường nằm 40 chỗ', 'Limousine 22 phòng', 'Ghế ngồi 29 chỗ', 'Ghế ngồi 45 chỗ'];

export default function Buses() {
  const { user } = useAuth();
  const { data, error, loading, reload } = useLoad(() => api.adminBuses());
  const [plate, setPlate] = useState('');
  const [type, setType] = useState(TYPES[0]);
  const [seats, setSeats] = useState('34');
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const save = async () => {
    const seatCount = Number(seats);
    if (!plate.trim()) return setFormError('Nhập biển số xe');
    if (!Number.isInteger(seatCount) || seatCount < 1 || seatCount > 60) return setFormError('Số ghế từ 1 đến 60');
    setSaving(true); setFormError(null);
    try {
      await api.createBus({ plate: plate.trim().toUpperCase(), type, seatCount });
      setPlate(''); await reload();
    } catch (e) { setFormError(errMsg(e)); } finally { setSaving(false); }
  };

  return (
    <Screen>
      <Card>
        <Title>Thêm xe</Title>
        <Field label="Biển số" value={plate} onChangeText={setPlate} placeholder="51B-123.45" autoCapitalize="characters" />
        <Chips label="Loại xe" value={type} onChange={(v) => { setType(v); const n = v.match(/(\d+)/); if (n) setSeats(n[1]); }}
          options={TYPES.map((t) => ({ value: t, label: t }))} />
        <Field label="Số ghế" value={seats} onChangeText={setSeats} keyboardType="number-pad" />
        <ErrorText error={formError} />
        <Button title="Thêm xe" onPress={save} loading={saving} />
      </Card>

      <Title>Danh sách xe ({data?.length ?? 0})</Title>
      <ErrorText error={error} />
      {loading && !data ? <Loading /> : data?.length === 0 ? <Empty text="Chưa có xe nào." /> : null}
      {data?.map((b) => (
        <Card key={b.id}>
          <Row style={{ justifyContent: 'space-between' }}>
            <Text style={{ fontWeight: '700', fontSize: 16, color: C.text }}>{b.plate}</Text>
            <Muted>{b.seatCount} ghế</Muted>
          </Row>
          <Muted>{b.type} · Xe #{b.id}{user?.role === 'ADMIN' ? ` · Nhà xe #${b.operatorId}` : ''}</Muted>
        </Card>
      ))}
    </Screen>
  );
}
