import { useLocalSearchParams, useRouter } from 'expo-router';
import * as WebBrowser from 'expo-web-browser';
import React, { useCallback, useEffect, useState } from 'react';
import { Alert, Platform, RefreshControl, Text, View } from 'react-native';
import { QrCode } from '../../components/QrCode';
import { C } from '../../components/theme';
import { Badge, Button, Card, ErrorText, KV, Loading, Muted, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { getApiUrl } from '../../lib/config';
import { BOOKING_STATUS, CANCEL_REASON, hhmm, vnd } from '../../lib/format';
import { useStomp } from '../../lib/realtime';
import type { Booking, BookingUpdate, Payment, PaymentPush, TripDetail } from '../../lib/types';

/** Link cong thanh toan do server tao co the la localhost -> doi sang dia chi may chu app dang dung (dien thoai that). */
const reachable = (url: string) => url.replace(/^https?:\/\/[^/]+/, getApiUrl());

function confirm(title: string, msg: string, onYes: () => void) {
  if (Platform.OS === 'web') { if (window.confirm(`${title}\n\n${msg}`)) onYes(); return; }
  Alert.alert(title, msg, [{ text: 'Không' }, { text: 'Đồng ý', style: 'destructive', onPress: onYes }]);
}

export default function BookingScreen() {
  const router = useRouter();
  const id = Number(useLocalSearchParams<{ id: string }>().id);
  const [b, setB] = useState<Booking | null>(null);
  const [trip, setTrip] = useState<TripDetail | null>(null);
  const [payment, setPayment] = useState<Payment | null>(null);
  const [now, setNow] = useState(Date.now());
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const bk = await api.booking(id);
      setB(bk);
      api.trip(bk.tripId).then(setTrip).catch(() => {});
      if (bk.status === 'PENDING_PAYMENT') api.payment(id).then(setPayment).catch(() => {}); // co the chua tao (Kafka bat dong bo)
    } catch (e) { setError((e as Error).message); }
  }, [id]);
  useEffect(() => { load(); }, [load]);
  useEffect(() => { const t = setInterval(() => setNow(Date.now()), 1000); return () => clearInterval(t); }, []);

  // Saga chay xong (thanh toan -> xac nhan / huy) -> server day ve qua WebSocket, khong can tai lai
  useStomp<BookingUpdate>('/user/queue/bookings', (u) => { if (u.bookingId === id) load(); });
  useStomp<PaymentPush>('/user/queue/payments', (p) => { if (p.bookingId === id) load(); });

  const pay = async () => {
    let p = payment;
    if (!p) { try { p = await api.payment(id); setPayment(p); } catch { setError('Đang khởi tạo thanh toán, thử lại sau giây lát'); return; } }
    await WebBrowser.openBrowserAsync(reachable(p.paymentUrl));
    load();
  };
  const cancel = () => confirm('Hủy vé?', b?.status === 'CONFIRMED'
    ? 'Bạn được hoàn tiền vé; phí dịch vụ không hoàn lại. Chỉ hủy được trước giờ chạy 2 tiếng.'
    : 'Ghế đang giữ sẽ được nhả cho người khác.', async () => {
    setBusy(true); setError(null);
    try { setB(await api.cancelBooking(id)); } catch (e) { setError((e as Error).message); } finally { setBusy(false); }
  });

  if (!b) return error ? <Screen><ErrorText error={error} /></Screen> : <Loading />;
  const st = BOOKING_STATUS[b.status] ?? { label: b.status, color: C.muted };
  const left = b.holdExpiresAt ? Math.max(0, Math.floor((new Date(b.holdExpiresAt).getTime() - now) / 1000)) : 0;
  const from = trip?.stops[b.fromStop], to = trip?.stops[b.toStop];

  return (
    <Screen onRefresh={<RefreshControl refreshing={false} onRefresh={load} />}>
      <Card>
        <View style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }}>
          <Title>Đơn #{b.id}</Title>
          <Badge label={st.label} color={st.color} />
        </View>
        {trip && <>
          <Text style={{ fontWeight: '700', color: C.text }}>{trip.routeName}</Text>
          <Muted>{from?.name} ({hhmm(from?.eta)}) → {to?.name} ({hhmm(to?.eta)})</Muted>
          <Muted>Xe {trip.busPlate} · Ghế {b.seatNos.join(', ')}</Muted>
        </>}
      </Card>

      {b.status === 'CONFIRMED' && b.ticketCode && (
        <Card style={{ alignItems: 'center' }}>
          <Title>Vé điện tử</Title>
          <QrCode value={b.ticketCode} size={210} />
          <Text style={{ fontSize: 20, fontWeight: '800', letterSpacing: 2, marginTop: 10, color: C.text }}>{b.ticketCode}</Text>
          <Muted>Đưa mã này cho phụ xe khi lên xe</Muted>
        </Card>
      )}

      <Card>
        <KV k="Giá vé" v={vnd(b.ticketAmount)} />
        <KV k="Phí dịch vụ" v={vnd(b.serviceFee)} />
        <KV k="Tổng" v={vnd(b.amount)} bold />
        {b.status === 'CANCELLED' && <>
          <KV k="Lý do hủy" v={CANCEL_REASON[b.cancelReason ?? ''] ?? b.cancelReason} />
          {b.refundAmount != null && Number(b.refundAmount) > 0 && <KV k="Hoàn lại" v={vnd(b.refundAmount)} bold />}
        </>}
      </Card>

      <ErrorText error={error} />
      {b.status === 'PENDING_PAYMENT' && <>
        <Card style={{ backgroundColor: '#fffbeb', borderColor: '#fde68a' }}>
          <Text style={{ color: '#92400e', textAlign: 'center' }}>
            Ghế đang được giữ · còn <Text style={{ fontWeight: '800' }}>{Math.floor(left / 60)}:{String(left % 60).padStart(2, '0')}</Text> để thanh toán
          </Text>
        </Card>
        <Button title={`Thanh toán ${vnd(b.amount)}`} onPress={pay} disabled={left === 0} />
        <View style={{ height: 10 }} />
      </>}
      {b.status === 'CONFIRMED' && <>
        <Button title="📍 Theo dõi xe trực tiếp" kind="secondary" onPress={() => router.push({ pathname: '/track/[tripId]', params: { tripId: b.tripId } })} />
        <View style={{ height: 10 }} />
      </>}
      {b.status !== 'CANCELLED' && <Button title="Hủy vé" kind="danger" onPress={cancel} loading={busy} />}
    </Screen>
  );
}
