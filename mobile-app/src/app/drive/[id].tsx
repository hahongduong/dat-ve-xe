import { Stack, useLocalSearchParams } from 'expo-router';
import React, { useState } from 'react';
import { Linking, RefreshControl, Text, View } from 'react-native';
import { C } from '../../components/theme';
import { Badge, Button, Card, Divider, Empty, ErrorText, Icon, KV, Loading, Muted, Notice, Row, Screen, Stat } from '../../components/ui';
import { api } from '../../lib/api';
import { useLoad } from '../../lib/data';
import { downloadFile } from '../../lib/download';
import { dayLabel, hhmm, isoDate, RIDE_STATUS, TRIP_STATUS, vnd } from '../../lib/format';
import type { Booking } from '../../lib/types';
import { useLocationShare } from '../../lib/useLocationShare';

/** Tai xe chay 1 chuyen: danh sach khach (goi, dia chi don), cap nhat da don / da tra, thu tien mat, chia se vi tri. */
export default function DriveTrip() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const tripId = Number(id);
  const { data, error, loading, reload } = useLoad(async () => {
    const trip = await api.driver.trip(tripId);
    const passengers = trip.status === 'PLANNED' ? [] : await api.driver.passengers(tripId).catch(() => [] as Booking[]);
    return { trip, passengers };
  }, [tripId]);
  const [msg, setMsg] = useState<{ kind: 'ok' | 'danger'; text: string } | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const loc = useLocationShare(tripId, data?.trip.busPlate);

  if (!data) return error ? <Screen><ErrorText error={error} /></Screen> : <Loading />;
  const { trip, passengers } = data;
  const run = async (key: string, fn: () => Promise<unknown>, ok?: string) => {
    setBusy(key); setMsg(null);
    try { await fn(); if (ok) setMsg({ kind: 'ok', text: ok }); await reload(); } catch (e) { setMsg({ kind: 'danger', text: (e as Error).message }); } finally { setBusy(null); }
  };
  const pax = passengers.reduce((s, b) => s + b.passengers, 0);
  const cashToCollect = passengers.filter((b) => b.paymentMethod === 'CASH' && !b.cashCollected).reduce((s, b) => s + b.amount, 0);
  const total = passengers.reduce((s, b) => s + b.amount, 0);
  const st = TRIP_STATUS[trip.status];

  return (
    <Screen refreshControl={<RefreshControl refreshing={loading} onRefresh={reload} />}>
      <Stack.Screen options={{ title: `${hhmm(trip.departureTime)} ${trip.routeName}` }} />
      <Card>
        <Row style={{ justifyContent: 'space-between' }}>
          <Badge label={st.label} color={st.color} />
          <Muted>{dayLabel(isoDate(new Date(trip.departureTime)))}</Muted>
        </Row>
        <Text style={{ fontSize: 18, fontWeight: '800', color: C.text, marginTop: 8 }}>{trip.routeName}</Text>
        <Muted>Xuất phát {hhmm(trip.departureTime)} · đón đến {hhmm(trip.pickupUntil)} · đến ~{hhmm(trip.arriveAt)} · {trip.busPlate}</Muted>
        <View style={{ flexDirection: 'row', gap: 10, marginTop: 12 }}>
          <Stat label="Khách" value={`${pax}/${trip.seatCount}`} icon="people-outline" color={C.driver} />
          <Stat label="Cần thu tiền mặt" value={vnd(cashToCollect)} icon="cash-outline" color={C.accent} />
        </View>
        <View style={{ gap: 8, marginTop: 12 }}>
          {trip.status === 'PLANNED' && <Button title="Xác nhận chạy (mở bán)" icon="checkmark-circle" style={{ backgroundColor: C.driver, borderColor: C.driver }}
            loading={busy === 'confirm'} onPress={() => run('confirm', () => api.driver.confirm(tripId), 'Đã mở bán, khách đã tìm thấy chuyến')} />}
          {trip.status === 'OPEN' && <Button title="Bắt đầu đi đón khách" icon="navigate" loading={busy === 'pick'}
            onPress={() => run('pick', () => api.driver.status(tripId, 'PICKING_UP'), 'Đã ngừng nhận khách mới. Gọi khách trước khi đến đón.')} />}
          {trip.status === 'PICKING_UP' && <>
            <Button title="Đón đủ khách - bắt đầu chạy" icon="speedometer" kind="success" loading={busy === 'run'}
              onPress={() => run('run', () => api.driver.status(tripId, 'RUNNING'), 'Chúc thượng lộ bình an!')} />
            <Button title="Mở lại nhận thêm khách" kind="ghost" small onPress={() => run('reopen', () => api.driver.status(tripId, 'OPEN'))} />
          </>}
          {trip.status === 'RUNNING' && <Button title="Hoàn thành chuyến" icon="flag" kind="success" loading={busy === 'done'}
            onPress={() => run('done', () => api.driver.status(tripId, 'COMPLETED'), 'Chuyến đã hoàn thành')} />}
          {['PICKING_UP', 'RUNNING'].includes(trip.status) && (
            <Button kind={loc.sharing ? 'danger' : 'secondary'} icon={loc.sharing ? 'stop-circle-outline' : 'locate-outline'}
              title={loc.sharing ? 'Dừng chia sẻ vị trí' : 'Chia sẻ vị trí cho khách theo dõi'} onPress={loc.sharing ? loc.stop : loc.start} />
          )}
          {loc.error && <ErrorText error={loc.error} />}
          {loc.sharing && <Muted>Đang gửi vị trí{loc.lastSent ? ` · lần cuối ${hhmm(loc.lastSent.toISOString())}` : ''}</Muted>}
        </View>
      </Card>
      {msg && <Notice kind={msg.kind} text={msg.text} />}

      <Row style={{ justifyContent: 'space-between', marginBottom: 8, marginTop: 4 }}>
        <Text style={{ fontSize: 16, fontWeight: '800', color: C.text }}>Danh sách khách ({passengers.length} vé)</Text>
        {passengers.length > 0 && <Button small kind="ghost" icon="download-outline" title="Excel" loading={busy === 'xls'}
          onPress={() => run('xls', () => downloadFile(`/api/bookings/manage/trips/${tripId}/manifest`, `danh-sach-khach-${tripId}.xlsx`))} />}
      </Row>
      {trip.status === 'PLANNED' && <Notice text="Chuyến chưa mở bán nên chưa có khách đặt." />}
      {trip.status !== 'PLANNED' && passengers.length === 0 && <Empty icon="people-outline" text="Chưa có khách đặt chỗ." />}
      {passengers.map((b) => {
        const rs = RIDE_STATUS[b.rideStatus];
        return (
          <Card key={b.id} style={{ borderLeftWidth: 4, borderLeftColor: rs.color }}>
            <Row style={{ justifyContent: 'space-between' }}>
              <View style={{ flex: 1 }}>
                <Text style={{ fontWeight: '800', fontSize: 16, color: C.text }}>{b.contactName}</Text>
                <Muted>{b.wholeCar ? 'Bao xe' : `${b.passengers} khách · ghế ${b.seatNos.join(', ')}`} · {b.ticketCode}</Muted>
              </View>
              <Badge label={rs.label} color={rs.color} />
            </Row>
            <Row style={{ gap: 8, marginTop: 10, alignItems: 'flex-start' }}>
              <Icon name="ellipse" size={11} color={C.primary} style={{ marginTop: 4 }} />
              <View style={{ flex: 1 }}><Text style={{ fontWeight: '700', color: C.text }}>{b.pickupAreaName}</Text><Muted>{b.pickupAddress}</Muted></View>
            </Row>
            <Row style={{ gap: 8, marginTop: 6, alignItems: 'flex-start' }}>
              <Icon name="location" size={13} color={C.accent} style={{ marginTop: 3 }} />
              <View style={{ flex: 1 }}><Text style={{ fontWeight: '700', color: C.text }}>{b.dropoffAreaName}</Text><Muted>{b.dropoffAddress}</Muted></View>
            </Row>
            {b.note ? <Notice kind="info" icon="chatbox-outline" text={b.note} /> : null}
            <Divider />
            <KV k={b.paymentMethod === 'CASH' ? (b.cashCollected ? 'Tiền mặt (đã thu)' : 'Thu tiền mặt') : 'Đã thanh toán online'} v={vnd(b.amount)} bold
              color={b.paymentMethod === 'CASH' && !b.cashCollected ? C.accent : C.ok} />
            <Row style={{ gap: 8, marginTop: 8, flexWrap: 'wrap' }}>
              <Button small kind="secondary" icon="call" title={b.contactPhone} onPress={() => Linking.openURL(`tel:${b.contactPhone}`)} />
              {b.rideStatus === 'WAITING' && <>
                <Button small icon="person-add" title="Đã đón" onPress={() => run('p' + b.id, () => api.driver.rideStatus(tripId, b.id, 'PICKED_UP'))} />
                <Button small kind="ghost" title="Không đến" onPress={() => run('n' + b.id, () => api.driver.rideStatus(tripId, b.id, 'NO_SHOW'), `Đã ghi nhận ${b.contactName} không đến`)} />
              </>}
              {b.rideStatus === 'PICKED_UP' && <Button small kind="success" icon="flag" title="Đã trả khách" onPress={() => run('d' + b.id, () => api.driver.rideStatus(tripId, b.id, 'DROPPED_OFF'))} />}
              {b.paymentMethod === 'CASH' && !b.cashCollected && b.rideStatus !== 'NO_SHOW' && (
                <Button small kind="ghost" icon="cash-outline" title="Đã thu tiền" onPress={() => run('c' + b.id, () => api.driver.cashCollected(tripId, b.id))} />
              )}
            </Row>
          </Card>
        );
      })}
      {passengers.length > 0 && <Muted style={{ textAlign: 'center' }}>Tổng tiền các vé: {vnd(total)}</Muted>}
      {['PLANNED', 'OPEN'].includes(trip.status) && (
        <Button title="Hủy chuyến" kind="ghost" icon="close-circle-outline" style={{ marginTop: 16 }} loading={busy === 'cancel'}
          onPress={() => run('cancel', () => api.driver.cancelTrip(tripId, 'Tài xế hủy chuyến'), 'Đã hủy chuyến. Khách được thông báo và hoàn tiền nếu đã trả.')} />
      )}
    </Screen>
  );
}
