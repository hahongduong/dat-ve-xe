import { useLocalSearchParams } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Platform, Text, View } from 'react-native';
import { LeafletMap } from '../../components/LeafletMap';
import type { MapData } from '../../components/mapHtml';
import { C } from '../../components/theme';
import { Badge, Button, Card, ErrorText, KV, Loading, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { RIDE_STATUS, hhmm, vnd } from '../../lib/format';
import { useStomp } from '../../lib/realtime';
import type { PoolTrip, RideRequest } from '../../lib/types';

export default function RideScreen() {
  const id = Number(useLocalSearchParams<{ id: string }>().id);
  const [r, setR] = useState<RideRequest | null>(null);
  const [trip, setTrip] = useState<PoolTrip | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const x = await api.ride(id);
      setR(x);
      setTrip(x.poolTripId && x.status === 'MATCHED' ? await api.poolTrip(x.poolTripId) : null);
    } catch (e) { setError((e as Error).message); }
  }, [id]);
  useEffect(() => { load(); }, [load]);
  useEffect(() => { // dang tim xe: hoi lai moi 5s (phong khi mat WebSocket)
    if (r?.status !== 'OPEN') return;
    const t = setInterval(load, 5000);
    return () => clearInterval(t);
  }, [r?.status, load]);
  useStomp('/user/queue/ridepool', load);
  // co khach khac duoc chen vao / huy -> lo trinh doi, gio don cua minh co the doi
  useStomp(trip ? `/topic/ridepool/${trip.id}` : null, load);

  const mapData = useMemo<MapData>(() => {
    if (!r) return { markers: [], lines: [] };
    if (!trip) return {
      markers: [{ id: 'p', lat: r.pickupLat, lng: r.pickupLng, color: C.ok, kind: 'pin', label: 'Đón' },
        { id: 'd', lat: r.dropoffLat, lng: r.dropoffLng, color: C.danger, kind: 'pin', label: 'Trả' }],
      lines: [], fitKey: 'req',
    };
    return {
      lines: [{ points: trip.stops.map((s) => [s.lat, s.lng] as [number, number]), color: C.primary }],
      markers: trip.stops.map((s, i) => {
        const me = s.requestId === id;
        return { id: 'st' + i, lat: s.lat, lng: s.lng, kind: me ? 'pin' as const : 'dot' as const,
          color: s.type === 'PICKUP' ? C.ok : C.danger,
          label: `${i + 1}. ${me ? (s.type === 'PICKUP' ? 'Bạn lên' : 'Bạn xuống') : s.type === 'PICKUP' ? 'Đón' : 'Trả'} ${hhmm(s.eta)}` };
      }),
      fitKey: 'trip' + trip.id + ':' + trip.stops.length,
    };
  }, [r, trip, id]);

  const cancel = async () => {
    if (Platform.OS === 'web' && !window.confirm('Hủy chuyến xe ghép?')) return;
    setBusy(true); setError(null);
    try { setR(await api.cancelRide(id)); setTrip(null); } catch (e) { setError((e as Error).message); } finally { setBusy(false); }
  };

  if (!r) return error ? <Screen><ErrorText error={error} /></Screen> : <Loading />;
  const st = RIDE_STATUS[r.status] ?? { label: r.status, color: C.muted };
  return (
    <Screen>
      <LeafletMap data={mapData} height={320} />
      <Card>
        <Row style={{ justifyContent: 'space-between' }}>
          <Title>Yêu cầu #{r.id}</Title>
          <Badge label={st.label} color={st.color} />
        </Row>
        {r.status === 'OPEN' && <Muted>⏳ Đang gom khách cùng hướng... hệ thống ghép theo lô mỗi 15 giây.</Muted>}
        <KV k="Khung giờ đón" v={`${hhmm(r.earliestPickup)} – ${hhmm(r.latestPickup)}`} />
        {r.pickupEta && <KV k="Xe đến đón lúc" v={hhmm(r.pickupEta)} bold />}
        <KV k="Quãng đường" v={`${r.distanceKm} km · ${r.passengers} người`} />
        <KV k="Giá đi ghép" v={vnd(r.fare)} bold />
      </Card>
      {trip && (
        <Card>
          <Title>Xe {trip.vehicleId}</Title>
          <Muted>{trip.riders} yêu cầu đi chung · lộ trình {trip.totalKm} km · {Math.round(trip.totalMinutes)} phút</Muted>
          {trip.stops.map((s, i) => (
            <View key={i} style={{ flexDirection: 'row', paddingVertical: 5 }}>
              <Text style={{ width: 26, fontWeight: '700', color: s.type === 'PICKUP' ? C.ok : C.danger }}>{i + 1}.</Text>
              <Text style={{ flex: 1, color: C.text, fontWeight: s.requestId === id ? '800' : '400' }}>
                {s.type === 'PICKUP' ? 'Đón' : 'Trả'} {s.requestId === id ? 'BẠN' : `khách #${s.requestId}`}
              </Text>
              <Text style={{ color: C.text }}>{hhmm(s.eta)}</Text>
            </View>
          ))}
        </Card>
      )}
      <ErrorText error={error} />
      {(r.status === 'OPEN' || r.status === 'MATCHED') && <Button title="Hủy chuyến" kind="danger" onPress={cancel} loading={busy} />}
    </Screen>
  );
}
