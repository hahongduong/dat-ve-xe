import { router } from 'expo-router';
import React from 'react';
import { Text } from 'react-native';
import { Stat, TRIP_STATUS, useLoad } from '../../components/admin';
import { C } from '../../components/theme';
import { Badge, Card, Empty, ErrorText, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { hhmm, isoDate, vnd } from '../../lib/format';

/** Tong quan cua NHA XE: so lieu hom nay / thang nay cua rieng nha xe minh. */
export default function OperatorHome() {
  const { user } = useAuth();
  const today = isoDate(new Date());
  const trips = useLoad(() => api.adminTrips(today));
  const rev = useLoad(() => api.revenue(today.slice(0, 8) + '01', today));
  const ops = useLoad(() => api.operators());
  const me = ops.data?.find((o) => o.id === user?.operatorId);

  const active = trips.data?.filter((t) => t.status !== 'CANCELLED') ?? [];
  const upcoming = active.filter((t) => new Date(t.departureTime) > new Date()).slice(0, 5);
  const mine = rev.data?.operators[0];

  return (
    <Screen>
      <Title>{me?.name ?? `Nhà xe #${user?.operatorId ?? '-'}`}</Title>
      <Muted style={{ marginBottom: 12 }}>
        Xin chào {user?.fullName}. Hoa hồng nền tảng: {me ? `${Math.round(Number(me.commissionRate) * 100)}%` : '…'} giá vé.
      </Muted>
      <Row style={{ flexWrap: 'wrap', gap: 10, marginBottom: 16, alignItems: 'stretch' }}>
        <Stat label="Chuyến hôm nay" value={trips.loading ? '…' : String(active.length)} />
        <Stat label="Vé bán tháng này" value={rev.loading ? '…' : String(mine?.tickets ?? 0)} />
        <Stat label="Tiền nhà xe nhận (tháng)" color={C.operator} value={rev.loading ? '…' : vnd(rev.data?.totalOperatorPayout)} />
      </Row>
      <ErrorText error={trips.error ?? rev.error} />

      <Title>Sắp xuất bến hôm nay</Title>
      {!trips.loading && upcoming.length === 0 && <Empty text="Không còn chuyến nào hôm nay." />}
      {upcoming.map((t) => {
        const st = TRIP_STATUS[t.status] ?? { label: t.status, color: C.muted };
        return (
          <Card key={t.id} onPress={() => router.push(`/track/${t.id}`)}>
            <Row style={{ justifyContent: 'space-between' }}>
              <Text style={{ fontWeight: '700', fontSize: 16, color: C.text }}>{hhmm(t.departureTime)} · {t.routeName}</Text>
              <Badge label={st.label} color={st.color} />
            </Row>
            <Muted>Xe {t.busPlate} · {t.seatCount} ghế · chạm để theo dõi xe</Muted>
          </Card>
        );
      })}
    </Screen>
  );
}
