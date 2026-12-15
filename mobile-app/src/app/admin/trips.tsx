import { router } from 'expo-router';
import React, { useState } from 'react';
import { Text } from 'react-native';
import { Chips, confirmAsync, errMsg, TRIP_STATUS, useLoad } from '../../components/admin';
import { C } from '../../components/theme';
import { Badge, Button, Card, Empty, ErrorText, Loading, Muted, Row, Screen } from '../../components/ui';
import { api } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { ddmm, hhmm, isoDate } from '../../lib/format';

const WEEKDAY = ['CN', 'T2', 'T3', 'T4', 'T5', 'T6', 'T7'];
const days = Array.from({ length: 7 }, (_, i) => { const d = new Date(); d.setDate(d.getDate() + i); return d; });

export default function AdminTrips() {
  const { user } = useAuth();
  const [date, setDate] = useState(isoDate(days[0]));
  const { data, error, loading, reload } = useLoad(() => api.adminTrips(date), [date]);
  const [busy, setBusy] = useState<number | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  const cancel = async (id: number, name: string, at: string) => {
    if (!(await confirmAsync('Hủy chuyến?', `${name} lúc ${hhmm(at)} ngày ${ddmm(at)}. Khách sẽ không đặt được chuyến này nữa.`))) return;
    setBusy(id); setActionError(null);
    try { await api.cancelTrip(id); await reload(); } catch (e) { setActionError(errMsg(e)); } finally { setBusy(null); }
  };

  return (
    <Screen>
      <Chips value={date} onChange={setDate}
        options={days.map((d, i) => ({ value: isoDate(d), label: i === 0 ? 'Hôm nay' : `${WEEKDAY[d.getDay()]} ${ddmm(d.toISOString())}` }))} />
      <ErrorText error={error ?? actionError} />
      {loading && !data ? <Loading /> : data?.length === 0 ? <Empty text="Không có chuyến nào trong ngày này." /> : null}
      {data?.map((t) => {
        const st = TRIP_STATUS[t.status] ?? { label: t.status, color: C.muted };
        return (
          <Card key={t.id}>
            <Row style={{ justifyContent: 'space-between' }}>
              <Text style={{ fontSize: 18, fontWeight: '700', color: C.text }}>{hhmm(t.departureTime)}</Text>
              <Badge label={st.label} color={st.color} />
            </Row>
            <Text style={{ color: C.text, fontWeight: '600', marginTop: 4 }}>{t.routeName}</Text>
            <Muted>
              Chuyến #{t.id} · Xe {t.busPlate} · {t.seatCount} ghế{user?.role === 'ADMIN' ? ` · Nhà xe #${t.operatorId}` : ''}
            </Muted>
            <Row style={{ gap: 8, marginTop: 10, flexWrap: 'wrap' }}>
              <Button title="Sơ đồ ghế" kind="secondary" style={{ paddingVertical: 8 }} onPress={() => router.push(`/trip/${t.id}`)} />
              <Button title="Theo dõi xe" kind="secondary" style={{ paddingVertical: 8 }} onPress={() => router.push(`/track/${t.id}`)} />
              {t.status === 'SCHEDULED' && (
                <Button title="Hủy chuyến" kind="danger" style={{ paddingVertical: 8 }} loading={busy === t.id}
                  onPress={() => cancel(t.id, t.routeName, t.departureTime)} />
              )}
            </Row>
          </Card>
        );
      })}
    </Screen>
  );
}
