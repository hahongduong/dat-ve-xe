import { useFocusEffect, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Pressable, ScrollView, Text, View } from 'react-native';
import { LeafletMap } from '../../components/LeafletMap';
import type { MapData } from '../../components/mapHtml';
import { C } from '../../components/theme';
import { Badge, Button, Card, ErrorText, KV, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { RIDE_STATUS, hhmm, vnd } from '../../lib/format';
import { useStomp } from '../../lib/realtime';
import type { LatLng, RideQuote, RideRequest, SimMetrics } from '../../lib/types';

const PLACES: (LatLng & { name: string })[] = [
  { name: 'Bến Thành', lat: 10.7725, lng: 106.698 },
  { name: 'Landmark 81', lat: 10.7950, lng: 106.7218 },
  { name: 'Sân bay TSN', lat: 10.8185, lng: 106.6588 },
  { name: 'Phú Mỹ Hưng', lat: 10.7290, lng: 106.7190 },
  { name: 'ĐH Quốc gia', lat: 10.8700, lng: 106.8030 },
  { name: 'Gò Vấp', lat: 10.8386, lng: 106.6655 },
  { name: 'Chợ Lớn', lat: 10.7540, lng: 106.6630 },
];

export default function Ride() {
  const router = useRouter();
  const { user } = useAuth();
  const [pickup, setPickup] = useState<LatLng | null>(PLACES[0]);
  const [dropoff, setDropoff] = useState<LatLng | null>(PLACES[4]);
  const [next, setNext] = useState<'pickup' | 'dropoff'>('pickup');
  const [pax, setPax] = useState(1);
  const [quote, setQuote] = useState<RideQuote | null>(null);
  const [mine, setMine] = useState<RideRequest[]>([]);
  const [sim, setSim] = useState<Record<string, SimMetrics> | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadMine = useCallback(() => { api.myRides().then(setMine).catch(() => {}); }, []);
  useFocusEffect(loadMine);
  useStomp('/user/queue/ridepool', loadMine); // ghep xong -> server day ve ngay

  useEffect(() => {
    setQuote(null);
    if (pickup && dropoff) api.rideQuote(pickup, dropoff, pax).then(setQuote).catch(() => {});
  }, [pickup, dropoff, pax]);

  const mapData = useMemo<MapData>(() => ({
    markers: [
      ...(pickup ? [{ id: 'p', ...pickup, color: C.ok, kind: 'pin' as const, label: 'Đón' }] : []),
      ...(dropoff ? [{ id: 'd', ...dropoff, color: C.danger, kind: 'pin' as const, label: 'Trả' }] : []),
    ],
    lines: pickup && dropoff ? [{ points: [[pickup.lat, pickup.lng], [dropoff.lat, dropoff.lng]], color: '#64748b', dashed: true }] : [],
    center: [10.79, 106.71], zoom: 11,
  }), [pickup, dropoff]);

  const onMapPress = (lat: number, lng: number) => {
    if (next === 'pickup') { setPickup({ lat, lng }); setNext('dropoff'); } else { setDropoff({ lat, lng }); setNext('pickup'); }
  };

  const run = async (key: string, f: () => Promise<unknown>) => {
    setBusy(key); setError(null);
    try { await f(); } catch (e) { setError((e as Error).message); } finally { setBusy(null); }
  };
  const request = () => run('req', async () => {
    const r = await api.requestRide(pickup!, dropoff!, pax);
    loadMine();
    router.push({ pathname: '/ride/[id]', params: { id: r.id } });
  });
  const canMatch = user?.role === 'ADMIN' || user?.role === 'OPERATOR';

  return (
    <Screen>
      <Card>
        <Title>Đặt xe ghép</Title>
        <Muted>Chạm bản đồ để chọn điểm <Text style={{ fontWeight: '700', color: next === 'pickup' ? C.ok : C.danger }}>
          {next === 'pickup' ? 'ĐÓN' : 'TRẢ'}</Text>, hoặc chọn nhanh:</Muted>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ marginVertical: 8 }}>
          {PLACES.map((pl) => (
            <Pressable key={pl.name} onPress={() => onMapPress(pl.lat, pl.lng)}
              style={{ paddingHorizontal: 10, paddingVertical: 6, borderRadius: 99, borderWidth: 1, borderColor: C.border, marginRight: 6, backgroundColor: C.card }}>
              <Text style={{ color: C.text }}>{pl.name}</Text>
            </Pressable>
          ))}
        </ScrollView>
      </Card>
      <LeafletMap data={mapData} height={280} onPress={onMapPress} />
      <Card>
        <Row style={{ justifyContent: 'space-between', marginBottom: 8 }}>
          <Muted>Số người</Muted>
          <Row>
            {[1, 2, 3].map((n) => (
              <Pressable key={n} onPress={() => setPax(n)} style={{ width: 36, height: 36, borderRadius: 18, marginLeft: 8, alignItems: 'center', justifyContent: 'center',
                backgroundColor: pax === n ? C.primary : C.card, borderWidth: 1, borderColor: pax === n ? C.primary : C.border }}>
                <Text style={{ color: pax === n ? '#fff' : C.text, fontWeight: '700' }}>{n}</Text>
              </Pressable>
            ))}
          </Row>
        </Row>
        {quote && <>
          <KV k="Quãng đường" v={`${quote.distanceKm} km`} />
          <KV k="Đi riêng" v={<Text style={{ textDecorationLine: 'line-through', color: C.muted }}>{vnd(quote.soloFare)}</Text>} />
          <KV k="Đi ghép (tiết kiệm 30%)" v={vnd(quote.poolFare)} bold />
        </>}
        <ErrorText error={error} />
        <Button title="Tìm xe ghép" onPress={request} loading={busy === 'req'} disabled={!pickup || !dropoff || !quote} style={{ marginTop: 6 }} />
        <Muted style={{ fontSize: 12, marginTop: 6, textAlign: 'center' }}>
          Hệ thống ghép bạn với khách cùng hướng, điểm đón trong bán kính 3 km hoặc nằm trên đường đi (lệch ≤ 2 km).
        </Muted>
        {canMatch && <Button title="⚡ Chạy ghép ngay (quản trị)" kind="secondary" style={{ marginTop: 10 }} loading={busy === 'match'}
          onPress={() => run('match', async () => { await api.matchNow(); loadMine(); })} />}
      </Card>

      {mine.length > 0 && <Title>Chuyến của tôi</Title>}
      {mine.map((r) => {
        const st = RIDE_STATUS[r.status] ?? { label: r.status, color: C.muted };
        return (
          <Card key={r.id} onPress={() => router.push({ pathname: '/ride/[id]', params: { id: r.id } })}>
            <Row style={{ justifyContent: 'space-between' }}>
              <Text style={{ fontWeight: '700', color: C.text }}>#{r.id} · {r.distanceKm} km · {r.passengers} người</Text>
              <Badge label={st.label} color={st.color} />
            </Row>
            <Muted>{r.pickupEta ? `Xe đón lúc ${hhmm(r.pickupEta)}` : `Khung đón ${hhmm(r.earliestPickup)}–${hhmm(r.latestPickup)}`} · {vnd(r.fare)}</Muted>
          </Card>
        );
      })}

      <Card>
        <Title>Hiệu quả thuật toán ghép</Title>
        <Muted>Mô phỏng 500 khách trong 60 phút ở 7 điểm nóng TP.HCM, so sánh các chiến lược.</Muted>
        {sim && Object.entries(sim).map(([k, m]) => (
          <View key={k} style={{ paddingVertical: 6, borderBottomWidth: 1, borderColor: C.border }}>
            <Text style={{ fontWeight: '700', color: C.text }}>{k.replace(/_/g, ' ')}</Text>
            <Muted style={{ fontSize: 12 }}>
              {m.vehiclesUsed} xe cho {m.requests} khách (−{m.vehiclesSavedPct}% xe, −{m.kmSavedPct}% km) · đi chung {m.sharedPct}% · đi vòng TB {m.avgDetourPct}% · {m.computeMillis} ms
            </Muted>
          </View>
        ))}
        <Button title={sim ? 'Chạy lại' : 'Chạy mô phỏng'} kind="secondary" style={{ marginTop: 8 }} loading={busy === 'sim'}
          onPress={() => run('sim', async () => setSim(await api.compare()))} />
      </Card>
    </Screen>
  );
}
