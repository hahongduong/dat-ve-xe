import React, { useState } from 'react';
import { RefreshControl, Text, View } from 'react-native';
import { DatePicker } from '../../components/DatePicker';
import { C } from '../../components/theme';
import { Badge, Button, Card, Empty, ErrorText, Muted, Notice, Row, Screen, Segmented, Stat } from '../../components/ui';
import { api } from '../../lib/api';
import { useLoad } from '../../lib/data';
import { hhmm, REQUEST_STATUS, today, TRIP_STATUS, vnd } from '../../lib/format';

/** Giam sat van hanh theo ngay: chuyen da mo ban, chuyen theo yeu cau. */
export default function Operations() {
  const [date, setDate] = useState(today());
  const [tab, setTab] = useState<'trips' | 'requests'>('trips');
  const [msg, setMsg] = useState<string | null>(null);
  const { data, error, loading, reload } = useLoad(async () => {
    const [trips, requests] = await Promise.all([api.admin.trips(date), api.admin.requests(date)]);
    return { trips, requests };
  }, [date]);
  const open = data?.trips.filter((t) => ['OPEN', 'PICKING_UP', 'RUNNING'].includes(t.status)).length ?? 0;
  const waiting = data?.requests.filter((r) => r.status === 'OPEN').length ?? 0;
  return (
    <Screen refreshControl={<RefreshControl refreshing={loading} onRefresh={reload} />}>
      <DatePicker label="Ngày" value={date} onChange={setDate} min="2024-01-01" max="2030-12-31" />
      <View style={{ flexDirection: 'row', gap: 10, marginBottom: 12 }}>
        <Stat label="Chuyến đang chạy / mở bán" value={String(open)} icon="bus-outline" color={C.admin} />
        <Stat label="Yêu cầu chưa có tài xế" value={String(waiting)} icon="hourglass-outline" color={C.warn} />
      </View>
      <Segmented value={tab} onChange={setTab} color={C.admin} options={[
        { value: 'trips', label: `Chuyến (${data?.trips.length ?? 0})` }, { value: 'requests', label: `Theo yêu cầu (${data?.requests.length ?? 0})` }]} />
      <ErrorText error={error} />
      {msg && <Notice kind="ok" text={msg} />}
      {tab === 'trips' && (data?.trips.length === 0 ? <Empty text="Không có chuyến nào được xác nhận chạy trong ngày." /> : data?.trips.map((t) => (
        <Card key={t.id}>
          <Row style={{ justifyContent: 'space-between' }}>
            <Text style={{ fontWeight: '800', fontSize: 16, color: C.text }}>{hhmm(t.departureTime)} · {t.routeName}</Text>
            <Badge label={TRIP_STATUS[t.status].label} color={TRIP_STATUS[t.status].color} />
          </Row>
          <Muted>{t.driverName} · {t.driverPhone} · {t.busPlate} ({t.vehicleTypeLabel}) · {vnd(t.seatPrice)}/ghế</Muted>
          {['OPEN', 'PICKING_UP'].includes(t.status) && (
            <Button small kind="ghost" title="Hủy chuyến (vi phạm)" style={{ alignSelf: 'flex-start', marginTop: 8 }}
              onPress={async () => { try { await api.admin.cancelTrip(t.id, 'Vi phạm quy định'); setMsg(`Đã hủy chuyến #${t.id}`); reload(); } catch (e) { setMsg((e as Error).message); } }} />
          )}
        </Card>
      )))}
      {tab === 'requests' && (data?.requests.length === 0 ? <Empty text="Không có yêu cầu nào." /> : data?.requests.map((r) => (
        <Card key={r.id}>
          <Row style={{ justifyContent: 'space-between' }}>
            <Text style={{ fontWeight: '800', color: C.text }}>{hhmm(r.departureTime)} · {r.pickupArea.name} → {r.dropoffArea.name}</Text>
            <Badge label={REQUEST_STATUS[r.status].label} color={REQUEST_STATUS[r.status].color} />
          </Row>
          <Muted>{r.contactName} {r.contactPhone} · {r.passengers} khách · {r.privateCar ? 'bao xe' : 'ghép'} · {vnd(r.price)}</Muted>
          {r.driver && <Muted>Tài xế: {r.driver.fullName} · {r.driver.plate}</Muted>}
        </Card>
      )))}
    </Screen>
  );
}
