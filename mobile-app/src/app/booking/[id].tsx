import * as WebBrowser from 'expo-web-browser';
import { router, useLocalSearchParams } from 'expo-router';
import React, { useEffect, useState } from 'react';
import { Linking, Platform, Text, View } from 'react-native';
import { QrCode } from '../../components/QrCode';
import { C } from '../../components/theme';
import { Avatar, Badge, Button, Card, Divider, ErrorText, Icon, KV, Loading, Muted, Notice, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { useLoad } from '../../lib/data';
import { BOOKING_STATUS, CANCEL_REASON, dayLabel, hhmm, initials, isoDate, RIDE_STATUS, TRIP_STATUS, vnd } from '../../lib/format';

export default function BookingDetail() {
  const { id, created } = useLocalSearchParams<{ id: string; created?: string }>();
  const { data, error, reload } = useLoad(async () => {
    const b = await api.booking(Number(id));
    const trip = await api.trip(b.tripId).catch(() => null);
    return { b, trip };
  }, [id]);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const [now, setNow] = useState(Date.now());
  useEffect(() => { const t = setInterval(() => setNow(Date.now()), 1000); return () => clearInterval(t); }, []);
  // don online dang cho thanh toan: tu cap nhat trang thai
  useEffect(() => {
    if (data?.b.status !== 'PENDING_PAYMENT') return;
    const t = setInterval(reload, 4000); return () => clearInterval(t);
  }, [data?.b.status]);

  if (!data) return error ? <Screen><ErrorText error={error} /></Screen> : <Loading />;
  const { b, trip } = data;
  const st = BOOKING_STATUS[b.status];
  const left = Math.max(0, Math.floor((new Date(b.holdExpiresAt).getTime() - now) / 1000));
  const canCancel = b.status === 'PENDING_PAYMENT' || (b.status === 'CONFIRMED' && b.rideStatus === 'WAITING' && new Date(b.departureTime).getTime() - now > 3600_000);

  const pay = async () => {
    setErr(null);
    try {
      const p = await api.payment(b.id);
      if (!p.paymentUrl) { setErr('Đang tạo phiên thanh toán, thử lại sau vài giây'); return; }
      if (Platform.OS === 'web') window.open(p.paymentUrl, '_blank'); else await WebBrowser.openBrowserAsync(p.paymentUrl);
      reload();
    } catch (e) { setErr((e as Error).message); }
  };
  const cancel = async () => {
    setBusy(true); setErr(null);
    try { await api.cancelBooking(b.id); reload(); } catch (e) { setErr((e as Error).message); } finally { setBusy(false); }
  };

  return (
    <Screen>
      {created && b.status === 'CONFIRMED' && <Notice kind="ok" text="Đặt chỗ thành công! Tài xế sẽ gọi cho bạn trước giờ đón." />}
      <Card style={{ alignItems: 'center' }}>
        <Badge label={st.label} color={st.color} />
        {b.status === 'CONFIRMED' && b.ticketCode ? (
          <>
            <View style={{ marginVertical: 14 }}><QrCode value={b.ticketCode} size={170} /></View>
            <Text style={{ fontSize: 22, fontWeight: '800', letterSpacing: 2, color: C.text }}>{b.ticketCode}</Text>
            <Muted>Đưa mã này cho tài xế khi lên xe</Muted>
            <View style={{ marginTop: 8 }}><Badge label={RIDE_STATUS[b.rideStatus].label} color={RIDE_STATUS[b.rideStatus].color} /></View>
          </>
        ) : b.status === 'PENDING_PAYMENT' ? (
          <View style={{ alignItems: 'center', marginTop: 10 }}>
            <Text style={{ fontSize: 28, fontWeight: '800', color: C.warn }}>{Math.floor(left / 60)}:{String(left % 60).padStart(2, '0')}</Text>
            <Muted>Thời gian giữ chỗ còn lại để thanh toán</Muted>
            <Button title={`Thanh toán ${vnd(b.amount)}`} icon="card" kind="accent" onPress={pay} style={{ marginTop: 12, minWidth: 240 }} />
          </View>
        ) : (
          <Muted style={{ marginTop: 8 }}>{CANCEL_REASON[b.cancelReason ?? ''] ?? b.cancelReason}{b.refundAmount ? ` · hoàn ${vnd(b.refundAmount)}` : ''}</Muted>
        )}
      </Card>

      <Card>
        <Row style={{ justifyContent: 'space-between' }}>
          <Title style={{ flex: 1 }}>{b.routeName}</Title>
          {trip && <Badge label={TRIP_STATUS[trip.status].label} color={TRIP_STATUS[trip.status].color} />}
        </Row>
        <Text style={{ color: C.text, fontWeight: "700" }}>{hhmm(b.departureTime)} · {dayLabel(isoDate(new Date(b.departureTime)))}</Text>
        <Divider />
        <Row style={{ gap: 10, alignItems: 'flex-start' }}>
          <Icon name="ellipse" size={12} color={C.primary} style={{ marginTop: 4 }} />
          <View style={{ flex: 1 }}><Text style={{ fontWeight: '700', color: C.text }}>{b.pickupAreaName}</Text><Muted>{b.pickupAddress}</Muted></View>
        </Row>
        <View style={{ width: 2, height: 16, backgroundColor: C.border, marginLeft: 5, marginVertical: 2 }} />
        <Row style={{ gap: 10, alignItems: 'flex-start' }}>
          <Icon name="location" size={14} color={C.accent} style={{ marginTop: 3 }} />
          <View style={{ flex: 1 }}><Text style={{ fontWeight: '700', color: C.text }}>{b.dropoffAreaName}</Text><Muted>{b.dropoffAddress}</Muted></View>
        </Row>
        <Divider />
        <KV k="Người đi" v={`${b.contactName} · ${b.contactPhone}`} />
        <KV k={b.wholeCar ? 'Bao xe' : 'Số ghế'} v={b.wholeCar ? `${b.passengers} chỗ` : `${b.passengers} (ghế ${b.seatNos.join(', ')})`} />
        {b.note ? <KV k="Ghi chú" v={b.note} /> : null}
        {b.surcharge ? <KV k="Phụ thu đón / trả" v={vnd(b.surcharge)} /> : null}
        <KV k={b.paymentMethod === 'CASH' ? 'Trả tiền mặt cho tài xế' : 'Đã / cần thanh toán online'} v={vnd(b.amount)} bold color={C.accent} />
      </Card>

      {trip && (
        <Card>
          <Row style={{ gap: 10 }}>
            <Avatar text={initials(trip.driverName)} color={C.driver} />
            <View style={{ flex: 1 }}>
              <Text style={{ fontWeight: '700', color: C.text }}>{trip.driverName}</Text>
              <Muted>{trip.vehicleTypeLabel} · {trip.busPlate}{trip.vehicleColor ? ` · ${trip.vehicleColor}` : ''}</Muted>
            </View>
            {b.status === 'CONFIRMED' && trip.driverPhone && (
              <Button small kind="secondary" icon="call" title="Gọi" onPress={() => Linking.openURL(`tel:${trip.driverPhone}`)} />
            )}
          </Row>
          {b.status === 'CONFIRMED' && ['PICKING_UP', 'RUNNING'].includes(trip.status) && (
            <Button title="Xem xe đang ở đâu" icon="navigate" kind="secondary" style={{ marginTop: 12 }}
              onPress={() => router.push({ pathname: '/track/[tripId]', params: { tripId: String(trip.id) } })} />
          )}
        </Card>
      )}
      <ErrorText error={err} />
      {canCancel && <Button title={b.status === 'PENDING_PAYMENT' ? 'Hủy giữ chỗ' : 'Hủy chỗ'} kind="ghost" icon="close-circle-outline" onPress={cancel} loading={busy} />}
      {b.status === 'CONFIRMED' && !canCancel && b.rideStatus === 'WAITING' && <Muted style={{ textAlign: 'center' }}>Đã quá hạn hủy trực tuyến (trước giờ đi 1 tiếng). Vui lòng gọi tài xế nếu không đi được.</Muted>}
    </Screen>
  );
}
