import React, { useState } from 'react';
import { Switch, Text } from 'react-native';
import { Chips, errMsg, useLoad } from '../../components/admin';
import { C } from '../../components/theme';
import { Button, Card, Empty, ErrorText, Field, Loading, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';

export default function Schedules() {
  const list = useLoad(() => api.adminSchedules());
  const routes = useLoad(() => api.adminRoutes());
  const buses = useLoad(() => api.adminBuses());
  const [routeId, setRouteId] = useState<number | null>(null);
  const [busId, setBusId] = useState<number | null>(null);
  const [time, setTime] = useState('07:00');
  const [saving, setSaving] = useState(false);
  const [toggling, setToggling] = useState<number | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const save = async () => {
    if (routeId == null || busId == null) return setFormError('Chọn tuyến và xe');
    const m = time.trim().match(/^(\d{1,2}):(\d{2})$/);
    if (!m || Number(m[1]) > 23 || Number(m[2]) > 59) return setFormError('Giờ chạy dạng HH:mm, ví dụ 07:30');
    setSaving(true); setFormError(null);
    try {
      await api.createSchedule({ routeId, busId, departureTime: `${m[1].padStart(2, '0')}:${m[2]}` });
      await list.reload();
    } catch (e) { setFormError(errMsg(e)); } finally { setSaving(false); }
  };

  const toggle = async (id: number, value: boolean) => {
    setToggling(id);
    try { await api.setScheduleActive(id, value); await list.reload(); } catch (e) { setFormError(errMsg(e)); } finally { setToggling(null); }
  };

  return (
    <Screen>
      <Card>
        <Title>Thêm lịch chạy</Title>
        <Muted style={{ marginBottom: 10 }}>Lịch chạy cố định mỗi ngày. Hệ thống tự sinh chuyến cho 14 ngày tới.</Muted>
        <Chips label="Tuyến" value={routeId} onChange={setRouteId}
          options={(routes.data ?? []).map((r) => ({ value: r.id, label: r.name }))} />
        <Chips label="Xe" value={busId} onChange={setBusId}
          options={(buses.data ?? []).map((b) => ({ value: b.id, label: `${b.plate} (${b.seatCount} ghế)` }))} />
        <Field label="Giờ xuất bến (HH:mm)" value={time} onChangeText={setTime} placeholder="07:30" />
        <ErrorText error={formError} />
        <Button title="Thêm lịch" onPress={save} loading={saving} />
      </Card>

      <Title>Lịch hiện có ({list.data?.length ?? 0})</Title>
      <ErrorText error={list.error ?? routes.error ?? buses.error} />
      {list.loading && !list.data ? <Loading /> : list.data?.length === 0 ? <Empty text="Chưa có lịch chạy." /> : null}
      {list.data?.map((sc) => (
        <Card key={sc.id} style={{ opacity: sc.active ? 1 : 0.6 }}>
          <Row style={{ justifyContent: 'space-between' }}>
            <Text style={{ fontSize: 18, fontWeight: '700', color: C.text }}>{sc.departureTime.slice(0, 5)}</Text>
            <Row style={{ gap: 6 }}>
              <Muted>{sc.active ? 'Đang chạy' : 'Tạm dừng'}</Muted>
              <Switch value={sc.active} disabled={toggling === sc.id} onValueChange={(v) => toggle(sc.id, v)}
                trackColor={{ true: C.primary, false: C.border }} />
            </Row>
          </Row>
          <Text style={{ color: C.text }}>{sc.routeName}</Text>
          <Muted>Xe {sc.busPlate} · Lịch #{sc.id}</Muted>
        </Card>
      ))}
    </Screen>
  );
}
