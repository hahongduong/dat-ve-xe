import { useRouter } from 'expo-router';
import React, { useEffect, useMemo, useState } from 'react';
import { Pressable, ScrollView, Text, View } from 'react-native';
import { C } from '../../components/theme';
import { Button, Card, Empty, ErrorText, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { duration, hhmm, isoDate, minutesBetween, vnd } from '../../lib/format';
import type { StopInfo, TripSearchResult } from '../../lib/types';

const WEEKDAY = ['CN', 'T2', 'T3', 'T4', 'T5', 'T6', 'T7'];

function Chips<T extends string>({ items, value, onChange, render }: { items: T[]; value: T; onChange: (v: T) => void; render?: (v: T) => string }) {
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ marginBottom: 12 }}>
      {items.map((it) => (
        <Pressable key={it} onPress={() => onChange(it)} style={{ paddingHorizontal: 12, paddingVertical: 7, borderRadius: 99, marginRight: 8,
          backgroundColor: it === value ? C.primary : C.card, borderWidth: 1, borderColor: it === value ? C.primary : C.border }}>
          <Text style={{ color: it === value ? '#fff' : C.text, fontWeight: '600' }}>{render ? render(it) : it}</Text>
        </Pressable>
      ))}
    </ScrollView>
  );
}

export default function Search() {
  const router = useRouter();
  const [stops, setStops] = useState<StopInfo[]>([]);
  const [from, setFrom] = useState('Hồ Chí Minh');
  const [to, setTo] = useState('Lâm Đồng');
  const days = useMemo(() => Array.from({ length: 7 }, (_, i) => isoDate(new Date(Date.now() + i * 86400000))), []);
  const [date, setDate] = useState(days[0]);
  const [results, setResults] = useState<TripSearchResult[] | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => { api.stops().then(setStops).catch((e) => setError(e.message)); }, []);
  const provinces = useMemo(() => [...new Set(stops.map((s) => s.province))], [stops]);
  useEffect(() => {
    if (provinces.length && !provinces.includes(from)) setFrom(provinces[0]);
    if (provinces.length && !provinces.includes(to)) setTo(provinces[provinces.length - 1]);
  }, [provinces]);

  const search = async () => {
    setBusy(true); setError(null);
    try { setResults(await api.search(from, to, date)); } catch (e) { setError((e as Error).message); } finally { setBusy(false); }
  };

  return (
    <Screen>
      <Card>
        <Muted>Điểm đi</Muted>
        <Chips items={provinces} value={from} onChange={setFrom} />
        <Row style={{ justifyContent: 'space-between' }}>
          <Muted>Điểm đến</Muted>
          <Pressable onPress={() => { setFrom(to); setTo(from); }}><Text style={{ color: C.primary, fontWeight: '700' }}>⇅ Đổi chiều</Text></Pressable>
        </Row>
        <Chips items={provinces} value={to} onChange={setTo} />
        <Muted>Ngày đi</Muted>
        <Chips items={days} value={date} onChange={setDate}
          render={(d) => { const x = new Date(d + 'T00:00:00'); return `${WEEKDAY[x.getDay()]} ${x.getDate()}/${x.getMonth() + 1}`; }} />
        <Button title="Tìm chuyến xe" onPress={search} loading={busy} disabled={from === to} />
        <ErrorText error={error} />
      </Card>

      {results && <Title>{results.length} chuyến · {from} → {to}</Title>}
      {results?.length === 0 && <Empty text="Không có chuyến phù hợp. Thử ngày khác nhé." />}
      {results?.map((t) => (
        <Card key={t.tripId} onPress={() => router.push({ pathname: '/trip/[id]', params: { id: t.tripId, from: t.fromStop, to: t.toStop } })}>
          <Row style={{ justifyContent: 'space-between' }}>
            <Text style={{ fontSize: 22, fontWeight: '800', color: C.text }}>{hhmm(t.boardAt)}</Text>
            <Muted>{duration(minutesBetween(t.boardAt, t.arriveAt))} · {t.km} km</Muted>
            <Text style={{ fontSize: 22, fontWeight: '800', color: C.text }}>{hhmm(t.arriveAt)}</Text>
          </Row>
          <Row style={{ justifyContent: 'space-between', marginTop: 2 }}>
            <Text style={{ color: C.text, flex: 1 }}>{t.fromStopName}</Text>
            <Text style={{ color: C.text, flex: 1, textAlign: 'right' }}>{t.toStopName}</Text>
          </Row>
          <View style={{ height: 1, backgroundColor: C.border, marginVertical: 10 }} />
          <Row style={{ justifyContent: 'space-between' }}>
            <View>
              <Text style={{ fontWeight: '600', color: C.text }}>{t.routeName}</Text>
              <Muted>{t.busType} · {t.seatCount} chỗ</Muted>
            </View>
            <View style={{ alignItems: 'flex-end' }}>
              <Text style={{ fontSize: 18, fontWeight: '800', color: C.primary }}>{vnd(t.price)}</Text>
              <Muted style={{ fontSize: 12 }}>+ phí dịch vụ {vnd(t.serviceFee)}</Muted>
            </View>
          </Row>
        </Card>
      ))}
    </Screen>
  );
}
