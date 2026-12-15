import { Stack, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useState } from 'react';
import { Text, View } from 'react-native';
import { SeatGrid } from '../../components/SeatGrid';
import { C } from '../../components/theme';
import { Button, Card, ErrorText, KV, Loading, Muted, Screen, Title } from '../../components/ui';
import { api, newIdempotencyKey } from '../../lib/api';
import { hhmm, vnd } from '../../lib/format';
import { useStomp } from '../../lib/realtime';
import type { Quote, SeatBatch, SeatMap, TripDetail } from '../../lib/types';

export default function TripScreen() {
  const router = useRouter();
  const p = useLocalSearchParams<{ id: string; from: string; to: string }>();
  const tripId = Number(p.id), from = Number(p.from), to = Number(p.to);
  const [trip, setTrip] = useState<TripDetail | null>(null);
  const [quote, setQuote] = useState<Quote | null>(null);
  const [map, setMap] = useState<SeatMap | null>(null);
  const [selected, setSelected] = useState<number[]>([]);
  const [idemKey] = useState(newIdempotencyKey);
  const [live, setLive] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [t, q, m] = await Promise.all([api.trip(tripId), api.quote(tripId, from, to), api.seatMap(tripId, from, to)]);
      setTrip(t); setQuote(q); setMap(m);
    } catch (e) { setError((e as Error).message); }
  }, [tripId, from, to]);
  useEffect(() => { load(); }, [load]);

  // Realtime: nguoi khac giu / mua ghe -> cap nhat ngay, bo chon neu ghe minh dang chon vua bi lay
  useStomp<SeatBatch>(`/topic/trips/${tripId}/seats`, (b) => {
    setLive((n) => n + 1);
    setMap((m) => {
      if (!m) return m;
      const changed = new Map(b.seats.map((s) => [s.seatNo, s]));
      const seats = m.seats.map((s) => {
        const c = changed.get(s.seatNo);
        return c ? { ...s, soldMask: c.soldMask, heldMask: c.heldMask, available: ((c.soldMask | c.heldMask) & m.segmentMask) === 0 } : s;
      });
      return { ...m, seats, availableCount: seats.filter((s) => s.available).length };
    });
  });
  useEffect(() => {
    if (!map) return;
    setSelected((sel) => sel.filter((n) => map.seats.find((s) => s.seatNo === n)?.available !== false));
  }, [map]);

  const toggle = (n: number) =>
    setSelected((sel) => (sel.includes(n) ? sel.filter((x) => x !== n) : sel.length >= 5 ? sel : [...sel, n]));

  const book = async () => {
    setBusy(true); setError(null);
    try {
      const b = await api.book({ tripId, seatNos: selected, fromStop: from, toStop: to }, idemKey);
      router.replace({ pathname: '/booking/[id]', params: { id: b.id } });
    } catch (e) {
      setError((e as Error).message);
      load(); // ghe vua bi nguoi khac giu -> tai lai so do
    } finally { setBusy(false); }
  };

  if (!trip || !quote || !map) return error ? <Screen><ErrorText error={error} /></Screen> : <Loading />;
  const fromName = trip.stops[from]?.name, toName = trip.stops[to]?.name;
  return (
    <Screen>
      <Stack.Screen options={{ title: trip.routeName }} />
      <Card>
        <Title>{fromName} → {toName}</Title>
        <Muted>Lên xe {hhmm(quote.boardAt)} · {quote.km} km · {trip.busType} · {trip.busPlate}</Muted>
        {quote.reasons.length > 0 && <Muted style={{ marginTop: 4, color: C.accent }}>Giá áp dụng: {quote.reasons.join(', ')}</Muted>}
      </Card>
      <Card>
        <View style={{ flexDirection: 'row', justifyContent: 'space-between', marginBottom: 8 }}>
          <Title>Chọn ghế (tối đa 5)</Title>
          <Muted>{map.availableCount}/{map.seatCount} trống{live ? ' · ● trực tiếp' : ''}</Muted>
        </View>
        <SeatGrid seats={map.seats} segmentMask={map.segmentMask} selected={selected} onToggle={toggle} />
        <Muted style={{ marginTop: 10, fontSize: 12 }}>
          Ghế được bán theo chặng: một ghế đã có người đi đoạn khác vẫn có thể trống cho chặng của bạn.
        </Muted>
      </Card>
      <Card>
        <KV k={`Giá vé × ${selected.length}`} v={vnd(quote.pricePerSeat * selected.length)} />
        <KV k="Phí dịch vụ" v={vnd(quote.serviceFeePerSeat * selected.length)} />
        <KV k="Tổng thanh toán" v={vnd(quote.totalPerSeat * selected.length)} bold />
        <ErrorText error={error} />
        <Button title={selected.length ? `Giữ ghế ${selected.join(', ')} & thanh toán` : 'Chọn ghế để tiếp tục'}
          onPress={book} loading={busy} disabled={!selected.length} style={{ marginTop: 8 }} />
        <Text style={{ color: C.muted, fontSize: 12, marginTop: 6, textAlign: 'center' }}>Ghế được giữ 10 phút để bạn thanh toán.</Text>
      </Card>
    </Screen>
  );
}
