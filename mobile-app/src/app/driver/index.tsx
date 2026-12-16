import { router, useFocusEffect } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { Linking, Pressable, RefreshControl, ScrollView, Text, View } from 'react-native';
import { DatePicker } from '../../components/DatePicker';
import { Select } from '../../components/Select';
import { Sheet } from '../../components/Sheet';
import { C } from '../../components/theme';
import { TimePicker } from '../../components/TimePicker';
import { Badge, Button, Card, Check, Empty, ErrorText, Icon, Muted, Notice, Row, Screen } from '../../components/ui';
import { api } from '../../lib/api';
import { useLoad } from '../../lib/data';
import { addDays, dayLabel, hhmm, isoDate, parseDate, REQUEST_STATUS, toInstant, today, TRIP_STATUS, vnd, WEEKDAYS } from '../../lib/format';
import type { DriverProfile, PlanDay, RouteView, Trip } from '../../lib/types';

const DAYS = 14;

export default function DriverPlan() {
  const [day, setDay] = useState(today());
  const [busyId, setBusyId] = useState<number | null>(null);
  const [msg, setMsg] = useState<{ kind: 'ok' | 'danger'; text: string } | null>(null);
  const [adding, setAdding] = useState(false);
  const [swap, setSwap] = useState<Trip | null>(null);
  const { data, error, loading, reload } = useLoad(async () => {
    const [me, plan, routes] = await Promise.all([api.driver.me(), api.driver.plan(today(), isoDate(addDays(new Date(), DAYS - 1))), api.driver.routes()]);
    return { me, plan, routes };
  }, []);
  useFocusEffect(useCallback(() => { reload(); }, [reload]));

  const plan = data?.plan ?? [];
  const current = plan.find((p) => p.date === day);
  const act = async (t: Trip, fn: () => Promise<unknown>, ok: string) => {
    setBusyId(t.id); setMsg(null);
    try { await fn(); setMsg({ kind: 'ok', text: ok }); await reload(); } catch (e) { setMsg({ kind: 'danger', text: (e as Error).message }); } finally { setBusyId(null); }
  };

  return (
    <View style={{ flex: 1 }}>
      <View style={{ backgroundColor: C.card, borderBottomWidth: 1, borderColor: C.border }}>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ padding: 10, gap: 8 }}>
          {plan.map((p) => <DayChip key={p.date} p={p} active={p.date === day} onPress={() => setDay(p.date)} />)}
        </ScrollView>
      </View>
      <Screen refreshControl={<RefreshControl refreshing={loading} onRefresh={reload} />}>
        {data?.me.status === 'PENDING' && (
          <Notice kind="warn" text="Hồ sơ đang chờ quản trị viên duyệt GPLX và giấy tờ xe. Bạn có thể thiết lập tuyến, lịch chạy; sau khi được duyệt mới xác nhận chạy và nhận khách được." />
        )}
        {data?.me.status === 'LOCKED' && <Notice kind="danger" text="Tài khoản tài xế đang bị khóa. Liên hệ quản trị viên." />}
        {data && data.routes.length === 0 && (
          <Notice kind="info" text={<View style={{ gap: 8 }}><Text style={{ color: C.text }}>Bắt đầu bằng cách tạo tuyến chạy (điểm đón / trả, giá ghế) và kế hoạch chạy hằng ngày.</Text>
            <Button small title="Tạo tuyến đầu tiên" onPress={() => router.push('/driver/fleet')} /></View>} />
        )}
        <ErrorText error={error} />
        {msg && <Notice kind={msg.kind} text={msg.text} />}

        <Row style={{ justifyContent: 'space-between', marginBottom: 10 }}>
          <Text style={{ fontSize: 17, fontWeight: '800', color: C.text }}>{dayLabel(day)}</Text>
          <Button small kind="secondary" icon="add" title="Thêm chuyến" onPress={() => setAdding(true)} style={{ borderColor: C.driver }} />
        </Row>

        {current?.driverOff && <Notice kind="warn" icon="bed-outline" text={`Ngày nghỉ${current.offReason ? `: ${current.offReason}` : ''}. Không có chuyến nào được tạo.`} />}
        {current && current.vehiclesOff.length > 0 && <Notice kind="info" icon="construct-outline" text={`Xe nghỉ: ${current.vehiclesOff.join(', ')}`} />}

        {current && current.trips.length === 0 && current.requests.length === 0 && !current.driverOff && (
          <Empty icon="calendar-clear-outline" text="Không có chuyến nào trong ngày. Thêm kế hoạch chạy ở mục Xe & tuyến hoặc nhận khách gọi xe." />
        )}

        {current?.trips.map((t) => (
          <Card key={t.id} onPress={t.status === 'PLANNED' || t.status === 'CANCELLED' ? undefined : () => router.push({ pathname: '/drive/[id]', params: { id: String(t.id) } })}
            style={{ opacity: t.status === 'CANCELLED' ? 0.55 : 1 }}>
            <Row style={{ justifyContent: 'space-between' }}>
              <Row style={{ gap: 10 }}>
                <Text style={{ fontSize: 22, fontWeight: '800', color: C.text }}>{hhmm(t.departureTime)}</Text>
                <Badge label={TRIP_STATUS[t.status].label} color={TRIP_STATUS[t.status].color} />
              </Row>
              <Text style={{ color: C.driver, fontWeight: '700' }}>{vnd(t.seatPrice)}/ghế</Text>
            </Row>
            <Text style={{ fontWeight: '700', color: C.text, marginTop: 6 }}>{t.routeName}</Text>
            <Muted>{t.busPlate} · {t.vehicleTypeLabel} · {t.scheduleId ? 'theo kế hoạch' : 'chuyến thêm'}{t.note ? ` · ${t.note}` : ''}</Muted>
            {t.status === 'PLANNED' && (
              <>
                <Muted style={{ marginTop: 6 }}>Khách chưa thấy chuyến này. Bấm xác nhận khi chắc chắn chạy (trong vòng 3 ngày trước giờ đi).</Muted>
                <Row style={{ gap: 8, marginTop: 10 }}>
                  <Button title="Xác nhận chạy" icon="checkmark-circle" kind="success" loading={busyId === t.id} style={{ flex: 2, backgroundColor: C.driver, borderColor: C.driver }}
                    onPress={() => act(t, () => api.driver.confirm(t.id), `Đã mở bán chuyến ${hhmm(t.departureTime)} ${t.routeName}. Khách đã có thể tìm thấy.`)} />
                  <Button title="Đổi xe" kind="ghost" small style={{ flex: 1 }} onPress={() => setSwap(t)} />
                  <Button title="Nghỉ" kind="ghost" small style={{ flex: 1 }} onPress={() => act(t, () => api.driver.cancelTrip(t.id, 'Tài xế không chạy'), 'Đã bỏ chuyến')} />
                </Row>
              </>
            )}
            {['OPEN', 'PICKING_UP', 'RUNNING'].includes(t.status) && (
              <Row style={{ gap: 6, marginTop: 8 }}><Icon name="people-outline" size={15} color={C.driver} /><Text style={{ color: C.driver, fontWeight: '600' }}>Xem khách & bắt đầu đón</Text><Icon name="chevron-forward" size={15} color={C.driver} /></Row>
            )}
          </Card>
        ))}

        {current?.requests.map((r) => (
          <Card key={'r' + r.id} style={{ borderLeftWidth: 4, borderLeftColor: C.accent }}>
            <Row style={{ justifyContent: 'space-between' }}>
              <Row style={{ gap: 10 }}><Text style={{ fontSize: 20, fontWeight: '800', color: C.text }}>{hhmm(r.departureTime)}</Text><Badge label="Theo yêu cầu" color={C.accent} /></Row>
              <Badge label={REQUEST_STATUS[r.status].label} color={REQUEST_STATUS[r.status].color} />
            </Row>
            <Text style={{ fontWeight: '700', color: C.text, marginTop: 6 }}>{r.pickupArea.name} → {r.dropoffArea.name}</Text>
            <Muted>{r.contactName} · {r.passengers} khách · {vnd(r.price)}</Muted>
            <Row style={{ gap: 8, marginTop: 8 }}>
              <Button small kind="secondary" icon="call" title="Gọi khách" onPress={() => Linking.openURL(`tel:${r.contactPhone}`)} />
              <Button small kind="ghost" title="Chi tiết" onPress={() => router.push('/driver/requests')} />
            </Row>
          </Card>
        ))}
      </Screen>
      {data && <AddTripSheet visible={adding} onClose={() => setAdding(false)} me={data.me} routes={data.routes} day={day}
        onDone={(m) => { setAdding(false); setMsg({ kind: 'ok', text: m }); reload(); }} />}
      {data && swap && <SwapSheet trip={swap} me={data.me} onClose={() => setSwap(null)} onDone={() => { setSwap(null); reload(); }} />}
    </View>
  );
}

function DayChip({ p, active, onPress }: { p: PlanDay; active: boolean; onPress: () => void }) {
  const d = parseDate(p.date);
  const open = p.trips.filter((t) => t.status !== 'PLANNED' && t.status !== 'CANCELLED').length + p.requests.length;
  const planned = p.trips.filter((t) => t.status === 'PLANNED').length;
  return (
    <Pressable onPress={onPress} style={{ width: 58, paddingVertical: 8, borderRadius: 12, alignItems: 'center', backgroundColor: active ? C.driver : p.driverOff ? '#f1f1f1' : C.line }}>
      <Text style={{ fontSize: 12, color: active ? '#d1f0ec' : C.muted, fontWeight: '600' }}>{p.date === today() ? 'Nay' : WEEKDAYS[(d.getDay() + 6) % 7]}</Text>
      <Text style={{ fontSize: 18, fontWeight: '800', color: active ? '#fff' : C.text }}>{d.getDate()}</Text>
      {p.driverOff ? <Text style={{ fontSize: 10.5, color: active ? '#fff' : C.danger, fontWeight: '700' }}>Nghỉ</Text> : (
        <Row style={{ gap: 3 }}>
          {open > 0 && <View style={{ width: 6, height: 6, borderRadius: 3, backgroundColor: active ? '#fff' : C.ok }} />}
          {planned > 0 && <View style={{ width: 6, height: 6, borderRadius: 3, backgroundColor: active ? '#9fded6' : C.muted }} />}
          {open + planned === 0 && <View style={{ height: 6 }} />}
        </Row>
      )}
    </Pressable>
  );
}

function AddTripSheet({ visible, onClose, me, routes, day, onDone }: {
  visible: boolean; onClose: () => void; me: DriverProfile; routes: RouteView[]; day: string; onDone: (msg: string) => void;
}) {
  const [routeId, setRouteId] = useState<number | null>(null);
  const [vehicleId, setVehicleId] = useState<number | null>(me.vehicles.find((v) => v.status === 'ACTIVE')?.id ?? null);
  const [date, setDate] = useState(day);
  const [time, setTime] = useState<string | null>(null);
  const [confirm, setConfirm] = useState(true);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const submit = async () => {
    if (!routeId || !vehicleId || !time) { setErr('Chọn tuyến, xe và giờ xuất phát'); return; }
    setBusy(true); setErr(null);
    try {
      const t = await api.driver.createTrip({ routeId, vehicleId, departureTime: toInstant(date, time), confirmNow: confirm });
      onDone(`Đã tạo chuyến ${hhmm(t.departureTime)} ${t.routeName}${confirm ? ' và mở bán' : ''}`);
    } catch (e) { setErr((e as Error).message); } finally { setBusy(false); }
  };
  return (
    <Sheet visible={visible} title="Thêm chuyến (tăng cường / chạy lẻ)" onClose={onClose}
      footer={<Button title="Tạo chuyến" onPress={submit} loading={busy} style={{ backgroundColor: C.driver, borderColor: C.driver }} />}>
      <ScrollView style={{ padding: 16 }}>
        <Select label="Tuyến" icon="git-branch-outline" value={routeId} onChange={setRouteId}
          options={routes.filter((r) => r.active).map((r) => ({ value: r.id, label: r.name, sub: `${vnd(r.seatPrice)}/ghế · ${r.durationMinutes} phút` }))} />
        <Select label="Xe" icon="car-outline" value={vehicleId} onChange={setVehicleId}
          options={me.vehicles.filter((v) => v.status === 'ACTIVE').map((v) => ({ value: v.id, label: v.plate, sub: `${v.typeLabel} · ${v.brandModel}` }))} />
        <Row style={{ gap: 10, marginBottom: 12 }}>
          <DatePicker compact label="Ngày" value={date} onChange={setDate} min={today()} max={isoDate(addDays(new Date(), 30))} />
          <TimePicker compact label="Giờ xuất phát" value={time} onChange={setTime} />
        </Row>
        <Check checked={confirm} onPress={() => setConfirm(!confirm)} label="Xác nhận chạy luôn (khách thấy và đặt được ngay)" />
        <ErrorText error={err} />
      </ScrollView>
    </Sheet>
  );
}

function SwapSheet({ trip, me, onClose, onDone }: { trip: Trip; me: DriverProfile; onClose: () => void; onDone: () => void }) {
  const [err, setErr] = useState<string | null>(null);
  const options = useMemo(() => me.vehicles.filter((v) => v.status === 'ACTIVE' && v.id !== trip.vehicleId), [me, trip]);
  return (
    <Sheet visible title={`Đổi xe cho chuyến ${hhmm(trip.departureTime)}`} onClose={onClose}>
      <View style={{ padding: 16 }}>
        {options.length === 0 ? <Muted>Bạn chưa có xe khác đang hoạt động.</Muted> : options.map((v) => (
          <Card key={v.id} onPress={async () => {
            try { await api.driver.updateTrip(trip.id, { vehicleId: v.id }); onDone(); } catch (e) { setErr((e as Error).message); }
          }}>
            <Text style={{ fontWeight: '700', color: C.text }}>{v.plate}</Text>
            <Muted>{v.typeLabel} · {v.brandModel}{v.issue ? ` · ${v.issue}` : ''}</Muted>
          </Card>
        ))}
        <ErrorText error={err} />
      </View>
    </Sheet>
  );
}
