import { router } from 'expo-router';
import React from 'react';
import { Text, View } from 'react-native';
import { useLoad } from '../../components/admin';
import { C } from '../../components/theme';
import { Card, Muted, Screen } from '../../components/ui';
import { api } from '../../lib/api';

/** Tab "Quan ly" cua nha xe: loi vao tuyen, xe, lich chay. */
export default function Manage() {
  const routes = useLoad(() => api.adminRoutes());
  const buses = useLoad(() => api.adminBuses());
  const schedules = useLoad(() => api.adminSchedules());
  const count = (n: unknown[] | null | undefined, loading: boolean) => (loading ? '…' : String(n?.length ?? 0));

  const items = [
    { href: '/manage/routes', icon: '🛣️', title: 'Tuyến đường', n: count(routes.data, routes.loading), desc: 'Danh sách tuyến, thêm tuyến mới' },
    { href: '/manage/buses', icon: '🚐', title: 'Xe', n: count(buses.data, buses.loading), desc: 'Đội xe của nhà xe' },
    { href: '/manage/schedules', icon: '🗓️', title: 'Lịch chạy', n: count(schedules.data, schedules.loading), desc: 'Lịch cố định mỗi ngày, bật / tắt' },
  ];
  return (
    <Screen>
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 10 }}>
        {items.map((i) => (
          <Card key={i.href} onPress={() => router.push(i.href as never)} style={{ flexGrow: 1, flexBasis: 220, marginBottom: 0 }}>
            <Text style={{ fontSize: 24 }}>{i.icon}</Text>
            <Text style={{ fontWeight: '700', fontSize: 16, color: C.text, marginTop: 6 }}>{i.title} ({i.n})</Text>
            <Muted>{i.desc}</Muted>
          </Card>
        ))}
      </View>
    </Screen>
  );
}
