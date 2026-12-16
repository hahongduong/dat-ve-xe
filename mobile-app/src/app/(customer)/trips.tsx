import { router, useFocusEffect } from 'expo-router';
import React, { useCallback, useState } from 'react';
import { RefreshControl, Text, View } from 'react-native';
import { C } from '../../components/theme';
import { Badge, Button, Card, Empty, ErrorText, Icon, Muted, Row, Screen, Segmented } from '../../components/ui';
import { api } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { useLoad } from '../../lib/data';
import { BOOKING_STATUS, dayLabel, hhmm, isoDate, REQUEST_STATUS, vnd } from '../../lib/format';

export default function MyTrips() {
  const { user } = useAuth();
  const [tab, setTab] = useState<'upcoming' | 'past'>('upcoming');
  const { data, error, loading, reload } = useLoad(async () => {
    if (!user) return { bookings: [], requests: [] };
    const [bookings, requests] = await Promise.all([api.myBookings(), api.myRequests()]);
    return { bookings, requests };
  }, [user?.id]);
  useFocusEffect(useCallback(() => { reload(); }, [reload]));

  if (!user) return (
    <Screen><Empty icon="ticket-outline" text="Đăng nhập để xem các chuyến đã đặt.">
      <Button title="Đăng nhập" onPress={() => router.push({ pathname: '/auth/login', params: { portal: 'CUSTOMER' } })} />
    </Empty></Screen>
  );

  const now = Date.now();
  const upcoming = (iso: string, active: boolean) => active && new Date(iso).getTime() + 6 * 3600_000 > now;
  const bookings = (data?.bookings ?? []).filter((b) => (tab === 'upcoming') === upcoming(b.departureTime, b.status !== 'CANCELLED' && b.rideStatus !== 'DROPPED_OFF'));
  const requests = (data?.requests ?? []).filter((r) => (tab === 'upcoming') === upcoming(r.departureTime, ['OPEN', 'ACCEPTED', 'PICKED_UP'].includes(r.status)));

  return (
    <Screen refreshControl={<RefreshControl refreshing={loading} onRefresh={reload} />}>
      <Segmented value={tab} onChange={setTab} options={[{ value: 'upcoming', label: 'Sắp đi' }, { value: 'past', label: 'Đã đi / đã hủy' }]} />
      <ErrorText error={error} />
      {bookings.length === 0 && requests.length === 0 && !loading && (
        <Empty icon="bus-outline" text={tab === 'upcoming' ? 'Bạn chưa có chuyến sắp đi.' : 'Chưa có lịch sử chuyến đi.'}>
          {tab === 'upcoming' && <Button title="Tìm chuyến ngay" kind="accent" icon="search" onPress={() => router.push('/')} />}
        </Empty>
      )}
      {bookings.map((b) => (
        <Card key={'b' + b.id} onPress={() => router.push({ pathname: '/booking/[id]', params: { id: String(b.id) } })}>
          <Row style={{ justifyContent: 'space-between', marginBottom: 6 }}>
            <Badge label={BOOKING_STATUS[b.status].label} color={BOOKING_STATUS[b.status].color} />
            <Muted>{b.ticketCode ?? `#${b.id}`}</Muted>
          </Row>
          <Text style={{ fontWeight: '800', fontSize: 16, color: C.text }}>{b.routeName}</Text>
          <Row style={{ gap: 6, marginTop: 4 }}>
            <Icon name="time-outline" size={15} />
            <Text style={{ color: C.text, fontWeight: '600' }}>{hhmm(b.departureTime)} · {dayLabel(isoDate(new Date(b.departureTime)))}</Text>
          </Row>
          <Muted style={{ marginTop: 4 }}>{b.pickupAreaName} → {b.dropoffAreaName}</Muted>
          <Row style={{ justifyContent: 'space-between', marginTop: 8 }}>
            <Muted>{b.wholeCar ? 'Bao xe' : `${b.passengers} ghế`} · {b.paymentMethod === 'CASH' ? 'Tiền mặt' : 'Online'}</Muted>
            <Text style={{ fontWeight: '800', color: C.accent }}>{vnd(b.amount)}</Text>
          </Row>
        </Card>
      ))}
      {requests.map((r) => (
        <Card key={'r' + r.id} onPress={() => router.push({ pathname: '/request/[id]', params: { id: String(r.id) } })}>
          <Row style={{ justifyContent: 'space-between', marginBottom: 6 }}>
            <Badge label={REQUEST_STATUS[r.status].label} color={REQUEST_STATUS[r.status].color} icon="navigate" />
            <Muted>Xe theo yêu cầu</Muted>
          </Row>
          <Text style={{ fontWeight: '800', fontSize: 16, color: C.text }}>{r.pickupArea.name} → {r.dropoffArea.name}</Text>
          <Muted style={{ marginTop: 4 }}>{hhmm(r.departureTime)} · {dayLabel(isoDate(new Date(r.departureTime)))} · {r.passengers} khách · {r.privateCar ? 'Bao xe' : 'Đi ghép'}</Muted>
          <View style={{ alignItems: 'flex-end', marginTop: 4 }}><Text style={{ fontWeight: '800', color: C.accent }}>{vnd(r.price)}</Text></View>
        </Card>
      ))}
    </Screen>
  );
}
