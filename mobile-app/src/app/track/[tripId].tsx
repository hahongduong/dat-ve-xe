import { useLocalSearchParams } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Text, View } from 'react-native';
import { LeafletMap } from '../../components/LeafletMap';
import { C } from '../../components/theme';
import { Button, Card, ErrorText, Loading, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { hhmm } from '../../lib/format';
import { useStomp } from '../../lib/realtime';
import type { Eta, Trip as TripDetail, VehicleLocation } from '../../lib/types';
import type { MapData } from '../../components/mapHtml';

export default function Track() {
  const tripId = Number(useLocalSearchParams<{ tripId: string }>().tripId);
  const [trip, setTrip] = useState<TripDetail | null>(null);
  const [bus, setBus] = useState<VehicleLocation | null>(null);
  const [eta, setEta] = useState<Eta | null>(null);
  const [sim, setSim] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadEta = useCallback(() => {
    api.eta(tripId).then((e) => { setEta(e); setBus((b) => b ?? { tripId, vehicleId: e.vehicleId, lat: e.lat, lng: e.lng, speedKmh: e.speedKmh, heading: 0, occurredAt: e.lastSeen }); })
      .catch(() => {}); // chua co GPS: xe chua chay
  }, [tripId]);
  useEffect(() => { api.trip(tripId).then(setTrip).catch((e) => setError(e.message)); loadEta(); }, [tripId]);
  // Vi tri GPS day qua WebSocket (server gioi han 1 tin/giay/chuyen); ETA tinh lai moi 5 giay
  useStomp<VehicleLocation>(`/topic/trips/${tripId}/location`, setBus);
  useEffect(() => { const t = setInterval(loadEta, 5000); return () => clearInterval(t); }, [loadEta]);

  const mapData = useMemo<MapData>(() => ({
    lines: trip ? [{ points: trip.stops.map((s) => [s.lat, s.lng] as [number, number]), color: C.primary }] : [],
    markers: [
      ...(trip?.stops ?? []).map((s) => ({ id: 's' + s.order, lat: s.lat, lng: s.lng, color: s.order === 0 ? C.primary : C.accent, label: s.name })),
      ...(bus ? [{ id: 'bus', lat: bus.lat, lng: bus.lng, color: C.accent, kind: 'bus' as const }] : []),
    ],
    fitKey: trip ? 'route' : undefined,
  }), [trip, bus]);

  const toggleSim = async () => {
    setError(null);
    try { if (sim) await api.stopSim(tripId); else await api.startSim(tripId); setSim(!sim); } catch (e) { setError((e as Error).message); }
  };

  if (!trip) return error ? <Screen><ErrorText error={error} /></Screen> : <Loading />;
  return (
    <Screen>
      <LeafletMap data={mapData} height={340} />
      <Card>
        <Row style={{ justifyContent: 'space-between' }}>
          <Title>{trip.routeName}</Title>
          <Muted>{trip.busPlate}</Muted>
        </Row>
        {bus
          ? <Muted>Xe {Math.round(bus.speedKmh)} km/h · cập nhật {hhmm(bus.occurredAt)}{eta ? ` · đã đi ${eta.kmTraveled} km` : ''}</Muted>
          : <Muted>Xe chưa phát tín hiệu GPS (chưa khởi hành).</Muted>}
      </Card>
      {eta && eta.upcoming.length > 0 && (
        <Card>
          <Title>Giờ đến dự kiến</Title>
          {eta.upcoming.map((s) => (
            <View key={s.order} style={{ flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 6, borderBottomWidth: 1, borderColor: C.border }}>
              <View style={{ flex: 1 }}>
                <Text style={{ fontWeight: '600', color: C.text }}>{s.name}</Text>
                <Muted style={{ fontSize: 12 }}>còn {s.remainingKm} km · lịch {hhmm(s.scheduledAt)}</Muted>
              </View>
              <View style={{ alignItems: 'flex-end' }}>
                <Text style={{ fontWeight: '800', color: C.text }}>{hhmm(s.eta)}</Text>
                {s.delayMinutes != null && (
                  <Text style={{ fontSize: 12, color: s.delayMinutes > 5 ? C.danger : C.ok }}>
                    {s.delayMinutes > 0 ? `trễ ${s.delayMinutes}'` : s.delayMinutes < 0 ? `sớm ${-s.delayMinutes}'` : 'đúng giờ'}
                  </Text>
                )}
              </View>
            </View>
          ))}
        </Card>
      )}
      <ErrorText error={error} />
      <Button title={sim ? '⏹ Dừng giả lập xe chạy' : '▶ Giả lập xe chạy (demo, tua nhanh x30)'} kind="secondary" onPress={toggleSim} />
    </Screen>
  );
}
