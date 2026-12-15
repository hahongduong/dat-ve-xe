import { useFocusEffect, useRouter } from 'expo-router';
import React, { useCallback, useState } from 'react';
import { RefreshControl, Text, View } from 'react-native';
import { C } from '../../components/theme';
import { Badge, Card, Empty, ErrorText, Muted, Screen } from '../../components/ui';
import { api } from '../../lib/api';
import { BOOKING_STATUS, ddmm, hhmm, vnd } from '../../lib/format';
import { useStomp } from '../../lib/realtime';
import type { Booking } from '../../lib/types';

export default function Tickets() {
  const router = useRouter();
  const [list, setList] = useState<Booking[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const load = useCallback(() => { api.myBookings().then(setList).catch((e) => setError(e.message)); }, []);
  useFocusEffect(load);
  useStomp('/user/queue/bookings', load);

  return (
    <Screen onRefresh={<RefreshControl refreshing={false} onRefresh={load} />}>
      <ErrorText error={error} />
      {list?.length === 0 && <Empty text="Bạn chưa có vé nào. Tìm chuyến ở tab đầu tiên nhé!" />}
      {list?.map((b) => {
        const st = BOOKING_STATUS[b.status] ?? { label: b.status, color: C.muted };
        return (
          <Card key={b.id} onPress={() => router.push({ pathname: '/booking/[id]', params: { id: b.id } })}>
            <View style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }}>
              <Text style={{ fontWeight: '700', color: C.text }}>{b.ticketCode ?? `Đơn #${b.id}`}</Text>
              <Badge label={st.label} color={st.color} />
            </View>
            <Muted>Chuyến #{b.tripId} · Ghế {b.seatNos.join(', ')} · đặt {hhmm(b.createdAt)} {ddmm(b.createdAt)}</Muted>
            <Text style={{ marginTop: 4, fontWeight: '700', color: C.primary }}>{vnd(b.amount)}</Text>
          </Card>
        );
      })}
    </Screen>
  );
}
