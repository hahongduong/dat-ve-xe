import { router, Stack, useLocalSearchParams } from 'expo-router';
import React, { useMemo, useState } from 'react';
import { Pressable, RefreshControl, ScrollView, Text, View } from 'react-native';
import { C } from '../components/theme';
import { TripCard } from '../components/TripCard';
import { Button, Chip, Empty, ErrorText, Icon, Loading, Muted, Row, Screen } from '../components/ui';
import { api } from '../lib/api';
import { useAreas, useLoad } from '../lib/data';
import { addDays, dayLabel, isoDate, parseDate, today } from '../lib/format';
import type { Trip } from '../lib/types';

type Sort = 'time' | 'price' | 'seats';
const SLOTS = [['all', 'Cả ngày'], ['sang', 'Sáng (trước 12h)'], ['chieu', 'Chiều (12h-18h)'], ['toi', 'Tối (sau 18h)']] as const;

export default function Search() {
  const p = useLocalSearchParams<{ pickupProvince: string; dropoffProvince: string; pickupAreaId?: string; dropoffAreaId?: string; date: string; time?: string; passengers: string }>();
  const pax = Number(p.passengers ?? 1);
  const areas = useAreas().data ?? [];
  const [date, setDate] = useState(p.date ?? today());
  const [sort, setSort] = useState<Sort>('time');
  const [slot, setSlot] = useState<(typeof SLOTS)[number][0]>('all');
  const [type, setType] = useState<string | null>(null);

  const { data, error, loading, reload } = useLoad(async () => {
    const trips = await api.search({ pickupProvince: p.pickupProvince, dropoffProvince: p.dropoffProvince, date,
      pickupAreaId: p.pickupAreaId ? Number(p.pickupAreaId) : undefined, dropoffAreaId: p.dropoffAreaId ? Number(p.dropoffAreaId) : undefined,
      time: date === p.date ? p.time : undefined });
    const avail = await api.availability(trips.map((t) => t.id)).catch(() => ({ available: {} as Record<string, number> }));
    return { trips, avail: avail.available };
  }, [date]);

  const types = useMemo(() => [...new Set((data?.trips ?? []).map((t) => t.vehicleTypeLabel))], [data]);
  const list = useMemo(() => {
    const seats = (t: Trip) => data?.avail[t.id] ?? t.seatCount;
    let l = (data?.trips ?? []).filter((t) => !type || t.vehicleTypeLabel === type).filter((t) => {
      const h = new Date(t.departureTime).getHours();
      return slot === 'all' || (slot === 'sang' ? h < 12 : slot === 'chieu' ? h >= 12 && h < 18 : h >= 18);
    });
    if (sort === 'price') l = [...l].sort((a, b) => a.seatPrice - b.seatPrice);
    if (sort === 'seats') l = [...l].sort((a, b) => seats(b) - seats(a));
    // chuyen du cho len truoc
    return [...l].sort((a, b) => Number(seats(b) >= pax) - Number(seats(a) >= pax));
  }, [data, sort, slot, type, pax]);

  const areaName = (id?: string) => (id ? areas.find((a) => a.id === Number(id))?.name : undefined);
  const title = `${areaName(p.pickupAreaId) ?? p.pickupProvince} → ${areaName(p.dropoffAreaId) ?? p.dropoffProvince}`;
  const days = Array.from({ length: 7 }, (_, i) => isoDate(addDays(parseDate(today()), i)));

  return (
    <>
      <Stack.Screen options={{ title }} />
      <View style={{ backgroundColor: C.card, borderBottomWidth: 1, borderColor: C.border }}>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ paddingHorizontal: 12, paddingVertical: 10, gap: 8 }}>
          {days.map((d) => {
            const on = d === date;
            return (
              <Pressable key={d} onPress={() => setDate(d)} style={{ paddingHorizontal: 14, paddingVertical: 8, borderRadius: 10, alignItems: 'center',
                backgroundColor: on ? C.primary : C.line }}>
                <Text style={{ color: on ? '#fff' : C.text, fontWeight: '700', fontSize: 13 }}>{dayLabel(d).split(',')[0]}</Text>
                <Text style={{ color: on ? '#dbe6ff' : C.muted, fontSize: 12 }}>{dayLabel(d).split(', ')[1]}</Text>
              </Pressable>
            );
          })}
        </ScrollView>
      </View>
      <Screen refreshControl={<RefreshControl refreshing={loading} onRefresh={reload} />}>
        <Row style={{ justifyContent: 'space-between', marginBottom: 10 }}>
          <Muted>{pax} khách{p.time && date === p.date ? ` · quanh ${p.time}` : ''}</Muted>
          <Row style={{ gap: 6 }}>
            {([['time', 'Giờ sớm'], ['price', 'Giá rẻ'], ['seats', 'Nhiều chỗ']] as [Sort, string][]).map(([k, l]) => (
              <Chip key={k} label={l} active={sort === k} onPress={() => setSort(k)} />
            ))}
          </Row>
        </Row>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8, paddingBottom: 12 }}>
          {SLOTS.map(([k, l]) => <Chip key={k} label={l} active={slot === k} onPress={() => setSlot(k)} />)}
          {types.length > 1 && types.map((t) => <Chip key={t} label={t} icon="car-outline" active={type === t} onPress={() => setType(type === t ? null : t)} />)}
        </ScrollView>
        <ErrorText error={error} />
        {loading && !data ? <Loading /> : list.length === 0 ? (
          <Empty icon="car-outline" text={`Chưa có tài xế xác nhận chạy ${title} vào ${dayLabel(date).toLowerCase()}. Tài xế thường xác nhận trước giờ chạy 1-2 ngày.`}>
            <Button title="Đăng yêu cầu xe riêng" icon="navigate" kind="accent" onPress={() => router.push('/requests')} />
          </Empty>
        ) : (
          <>
            <Muted style={{ marginBottom: 8 }}>{list.length} chuyến tài xế đã xác nhận chạy</Muted>
            {list.map((t) => (
              <TripCard key={t.id} trip={t} available={data?.avail[t.id]} passengers={pax}
                onPress={() => router.push({ pathname: '/trip/[id]', params: { id: String(t.id), passengers: String(pax),
                  ...(p.pickupAreaId ? { pickupAreaId: p.pickupAreaId } : {}), ...(p.dropoffAreaId ? { dropoffAreaId: p.dropoffAreaId } : {}) } })} />
            ))}
            <Row style={{ gap: 6, justifyContent: 'center', marginTop: 8 }}>
              <Icon name="information-circle-outline" color={C.muted} size={16} />
              <Muted>Chỉ hiển thị chuyến tài xế đã bấm "Xác nhận chạy".</Muted>
            </Row>
          </>
        )}
      </Screen>
    </>
  );
}
