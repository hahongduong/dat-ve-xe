import { useFocusEffect } from 'expo-router';
import React, { useCallback, useState } from 'react';
import { Linking, RefreshControl, ScrollView, Text, View } from 'react-native';
import { Sheet } from '../../components/Sheet';
import { C } from '../../components/theme';
import { Badge, Button, Card, Chip, Divider, Empty, ErrorText, Icon, Muted, Notice, Row, Screen, Segmented } from '../../components/ui';
import { api } from '../../lib/api';
import { useLoad, useMeta } from '../../lib/data';
import { addDays, dayLabel, hhmm, isoDate, REQUEST_STATUS, today, vnd } from '../../lib/format';
import type { RideRequest, Vehicle } from '../../lib/types';

/** Khach dang yeu cau chuyen rieng -> tai xe tu chon nhan (khong ghep tu dong). */
export default function DriverRequests() {
  const [tab, setTab] = useState<'open' | 'mine'>('open');
  const [province, setProvince] = useState<string | null>(null);
  const [accepting, setAccepting] = useState<RideRequest | null>(null);
  const [msg, setMsg] = useState<{ kind: 'ok' | 'danger'; text: string } | null>(null);
  const provinces = useMeta().data?.provinces ?? [];
  const { data, error, loading, reload } = useLoad(async () => {
    const [open, me, plan] = await Promise.all([api.driver.openRequests(province ?? undefined), api.driver.me(),
      api.driver.plan(today(), isoDate(addDays(new Date(), 7)))]);
    const mine = plan.flatMap((d) => d.requests).filter((r) => ['ACCEPTED', 'PICKED_UP'].includes(r.status));
    return { open, me, mine };
  }, [province]);
  useFocusEffect(useCallback(() => { reload(); }, [reload]));
  const vehicles = (data?.me.vehicles ?? []).filter((v) => v.status === 'ACTIVE');

  const doAction = async (r: RideRequest, a: 'picked_up' | 'completed' | 'no_show' | 'release', ok: string) => {
    setMsg(null);
    try { await api.driver.requestAction(r.id, a); setMsg({ kind: 'ok', text: ok }); reload(); } catch (e) { setMsg({ kind: 'danger', text: (e as Error).message }); }
  };

  return (
    <Screen refreshControl={<RefreshControl refreshing={loading} onRefresh={reload} />}>
      <Segmented value={tab} onChange={setTab} color={C.driver} options={[
        { value: 'open', label: `Đang chờ nhận${data ? ` (${data.open.length})` : ''}`, icon: 'hand-left-outline' },
        { value: 'mine', label: `Đã nhận${data ? ` (${data.mine.length})` : ''}`, icon: 'checkmark-done-outline' }]} />
      {data?.me.status !== 'ACTIVE' && data && <Notice kind="warn" text="Hồ sơ chưa được duyệt nên chưa nhận được yêu cầu." />}
      <ErrorText error={error} />
      {msg && <Notice kind={msg.kind} text={msg.text} />}

      {tab === 'open' && (
        <>
          <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8, paddingBottom: 12 }}>
            <Chip label="Tất cả tỉnh" active={!province} onPress={() => setProvince(null)} />
            {provinces.map((p) => <Chip key={p} label={p} active={province === p} onPress={() => setProvince(p)} />)}
          </ScrollView>
          {data && data.open.length === 0 && <Empty icon="hand-left-outline" text="Chưa có khách nào gọi xe phù hợp với xe của bạn trong 3 ngày tới." />}
          {data?.open.map((r) => (
            <Card key={r.id}>
              <Row style={{ justifyContent: 'space-between' }}>
                <Text style={{ fontWeight: '800', fontSize: 17, color: C.text }}>{hhmm(r.departureTime)} · {dayLabel(isoDate(new Date(r.departureTime)))}</Text>
                <Text style={{ fontWeight: '800', fontSize: 17, color: C.accent }}>{vnd(r.price)}</Text>
              </Row>
              <Row style={{ gap: 6, marginTop: 8 }}>
                <Badge label={r.privateCar ? 'Bao xe' : 'Đi ghép'} color={r.privateCar ? C.primary : C.driver} />
                <Badge label={`${r.passengers} khách`} color={C.sub} icon="people" />
                <Badge label={`~${Math.round(r.distanceKm)} km`} color={C.sub} />
              </Row>
              <Route r={r} />
              {r.note ? <Muted style={{ marginTop: 6 }}>Ghi chú: {r.note}</Muted> : null}
              <Muted style={{ marginTop: 6 }}>Khách: {r.contactName} · {r.contactPhone} (hiện đầy đủ sau khi nhận)</Muted>
              <Button title="Nhận chuyến này" icon="checkmark-circle" style={{ marginTop: 12, backgroundColor: C.driver, borderColor: C.driver }}
                disabled={data.me.status !== 'ACTIVE'} onPress={() => setAccepting(r)} />
            </Card>
          ))}
        </>
      )}

      {tab === 'mine' && (
        <>
          {data && data.mine.length === 0 && <Empty icon="checkmark-done-outline" text="Bạn chưa nhận chuyến theo yêu cầu nào sắp tới." />}
          {data?.mine.map((r) => (
            <Card key={r.id}>
              <Row style={{ justifyContent: 'space-between' }}>
                <Text style={{ fontWeight: '800', fontSize: 17, color: C.text }}>{hhmm(r.departureTime)} · {dayLabel(isoDate(new Date(r.departureTime)))}</Text>
                <Badge label={REQUEST_STATUS[r.status].label} color={REQUEST_STATUS[r.status].color} />
              </Row>
              <Route r={r} />
              <Divider />
              <Row style={{ justifyContent: 'space-between' }}>
                <View><Text style={{ fontWeight: '700', color: C.text }}>{r.contactName}</Text><Muted>{r.passengers} khách · thu {vnd(r.price)}</Muted></View>
                <Button small kind="secondary" icon="call" title={r.contactPhone} onPress={() => Linking.openURL(`tel:${r.contactPhone}`)} />
              </Row>
              <Row style={{ gap: 8, marginTop: 12, flexWrap: 'wrap' }}>
                {r.status === 'ACCEPTED' && <>
                  <Button small title="Đã đón khách" icon="person-add" kind="primary" onPress={() => doAction(r, 'picked_up', 'Đã đón khách')} />
                  <Button small title="Khách không đến" kind="ghost" onPress={() => doAction(r, 'no_show', 'Đã báo khách không đến')} />
                  <Button small title="Trả lại" kind="ghost" onPress={() => doAction(r, 'release', 'Đã trả yêu cầu cho tài xế khác')} />
                </>}
                {r.status === 'PICKED_UP' && <Button small title="Hoàn thành chuyến" icon="flag" kind="success" onPress={() => doAction(r, 'completed', 'Chuyến hoàn thành')} />}
              </Row>
            </Card>
          ))}
        </>
      )}
      {accepting && <AcceptSheet r={accepting} vehicles={vehicles} onClose={() => setAccepting(null)}
        onDone={(m) => { setAccepting(null); setMsg({ kind: 'ok', text: m }); setTab('mine'); reload(); }} />}
    </Screen>
  );
}

function Route({ r }: { r: RideRequest }) {
  return (
    <View style={{ marginTop: 10, gap: 6 }}>
      <Row style={{ gap: 8, alignItems: 'flex-start' }}>
        <Icon name="ellipse" size={11} color={C.primary} style={{ marginTop: 4 }} />
        <View style={{ flex: 1 }}><Text style={{ fontWeight: '700', color: C.text }}>{r.pickupArea.name} · {r.pickupArea.province}</Text><Muted>{r.pickupAddress}</Muted></View>
      </Row>
      <Row style={{ gap: 8, alignItems: 'flex-start' }}>
        <Icon name="location" size={13} color={C.accent} style={{ marginTop: 3 }} />
        <View style={{ flex: 1 }}><Text style={{ fontWeight: '700', color: C.text }}>{r.dropoffArea.name} · {r.dropoffArea.province}</Text><Muted>{r.dropoffAddress}</Muted></View>
      </Row>
    </View>
  );
}

function AcceptSheet({ r, vehicles, onClose, onDone }: { r: RideRequest; vehicles: Vehicle[]; onClose: () => void; onDone: (m: string) => void }) {
  const fit = vehicles.filter((v) => v.seatCount >= r.passengers);
  const [err, setErr] = useState<string | null>(null);
  const [busy, setBusy] = useState<number | null>(null);
  const accept = async (v: Vehicle) => {
    setBusy(v.id); setErr(null);
    try { await api.driver.accept(r.id, v.id); onDone(`Đã nhận chuyến ${hhmm(r.departureTime)}. Hãy gọi xác nhận với khách ${r.contactName}.`); }
    catch (e) { setErr((e as Error).message); } finally { setBusy(null); }
  };
  return (
    <Sheet visible title="Chọn xe chạy chuyến này" onClose={onClose}>
      <View style={{ padding: 16 }}>
        {fit.length === 0 && <Muted>Không có xe nào đủ {r.passengers} chỗ.</Muted>}
        {fit.map((v) => (
          <Card key={v.id} onPress={() => accept(v)}>
            <Row style={{ justifyContent: 'space-between' }}>
              <View><Text style={{ fontWeight: '800', color: C.text }}>{v.plate}</Text><Muted>{v.typeLabel} · {v.brandModel}</Muted></View>
              {busy === v.id ? <Muted>Đang nhận...</Muted> : <Icon name="chevron-forward" color={C.driver} />}
            </Row>
          </Card>
        ))}
        <ErrorText error={err} />
      </View>
    </Sheet>
  );
}
