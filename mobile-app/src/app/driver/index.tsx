import { router } from 'expo-router';
import React, { useState } from 'react';
import { Text } from 'react-native';
import { Chips, TRIP_STATUS, useLoad } from '../../components/admin';
import { C } from '../../components/theme';
import { Badge, Card, Empty, ErrorText, Loading, Muted, Row, Screen } from '../../components/ui';
import { api } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { hhmm, isoDate } from '../../lib/format';

/** Danh sach chuyen cua nha xe tai xe thuoc ve, hom nay / ngay mai. Cham vao 1 chuyen de chay chuyen. */
export default function DriverHome() {
  const { user } = useAuth();
  const today = new Date(), tomorrow = new Date(); tomorrow.setDate(today.getDate() + 1);
  const [date, setDate] = useState(isoDate(today));
  const { data, error, loading } = useLoad(() => api.adminTrips(date), [date]);
  const trips = data?.filter((t) => t.status !== 'CANCELLED' && t.status !== 'COMPLETED') ?? [];

  return (
    <Screen>
      <Muted style={{ marginBottom: 10 }}>Xin chào {user?.fullName}. Chọn chuyến bạn chạy để soát vé và chia sẻ vị trí xe.</Muted>
      <Chips value={date} onChange={setDate}
        options={[{ value: isoDate(today), label: 'Hôm nay' }, { value: isoDate(tomorrow), label: 'Ngày mai' }]} />
      <ErrorText error={error} />
      {loading && !data ? <Loading /> : trips.length === 0 ? <Empty text="Không có chuyến nào cần chạy." /> : null}
      {trips.map((t) => {
        const st = TRIP_STATUS[t.status] ?? { label: t.status, color: C.muted };
        return (
          <Card key={t.id} onPress={() => router.push(`/drive/${t.id}`)}>
            <Row style={{ justifyContent: 'space-between' }}>
              <Text style={{ fontSize: 20, fontWeight: '700', color: C.text }}>{hhmm(t.departureTime)}</Text>
              <Badge label={st.label} color={st.color} />
            </Row>
            <Text style={{ color: C.text, fontWeight: '600', marginTop: 2 }}>{t.routeName}</Text>
            <Muted>Xe {t.busPlate} · {t.seatCount} ghế · Chuyến #{t.id}</Muted>
          </Card>
        );
      })}
    </Screen>
  );
}
