import { router } from 'expo-router';
import React from 'react';
import { Text, View } from 'react-native';
import { Stat, useLoad } from '../../components/admin';
import { C } from '../../components/theme';
import { Card, ErrorText, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { isoDate, vnd } from '../../lib/format';

type Item = { href: string; icon: string; title: string; desc: string; adminOnly?: boolean };
const ITEMS: Item[] = [
  { href: '/admin/trips', icon: '🚌', title: 'Chuyến xe', desc: 'Xem chuyến theo ngày, hủy chuyến' },
  { href: '/admin/revenue', icon: '💰', title: 'Doanh thu', desc: 'Đối soát vé, phí dịch vụ, hoa hồng' },
  { href: '/admin/routes', icon: '🛣️', title: 'Tuyến đường', desc: 'Danh sách tuyến, thêm tuyến mới' },
  { href: '/admin/buses', icon: '🚐', title: 'Xe', desc: 'Danh sách xe, thêm xe' },
  { href: '/admin/schedules', icon: '🗓️', title: 'Lịch chạy', desc: 'Lịch cố định mỗi ngày, bật / tắt' },
  { href: '/admin/stops', icon: '📍', title: 'Điểm dừng', desc: 'Thêm điểm đón / trả khách', adminOnly: true },
  { href: '/admin/staff', icon: '👥', title: 'Nhân viên', desc: 'Tài khoản nhà xe, tài xế, quản trị', adminOnly: true },
];

export default function AdminHome() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const today = isoDate(new Date());
  const monthStart = today.slice(0, 8) + '01';
  const trips = useLoad(() => api.adminTrips(today));
  const rev = useLoad(() => api.revenue(monthStart, today));

  const running = trips.data?.filter((t) => t.status !== 'CANCELLED').length ?? 0;
  const tickets = rev.data?.operators.reduce((n, o) => n + o.tickets, 0) ?? 0;

  return (
    <Screen>
      <Muted style={{ marginBottom: 12 }}>
        {isAdmin ? 'Quản trị viên: bạn đang xem dữ liệu toàn sàn.'
          : `Bạn chỉ xem và sửa được dữ liệu của nhà xe mình (#${user?.operatorId ?? '-'}).`}
      </Muted>
      <Row style={{ flexWrap: 'wrap', gap: 10, marginBottom: 16, alignItems: 'stretch' }}>
        <Stat label="Chuyến hôm nay" value={trips.loading ? '…' : String(running)} />
        <Stat label="Vé đã bán tháng này" value={rev.loading ? '…' : String(tickets)} />
        <Stat label={isAdmin ? 'Doanh thu nền tảng (tháng)' : 'Tiền nhà xe nhận (tháng)'} color={C.primary}
          value={rev.loading ? '…' : vnd(isAdmin ? rev.data?.totalPlatformRevenue : rev.data?.totalOperatorPayout)} />
      </Row>
      <ErrorText error={trips.error ?? rev.error} />
      <Title>Quản lý</Title>
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 10 }}>
        {ITEMS.filter((i) => isAdmin || !i.adminOnly).map((i) => (
          <Card key={i.href} onPress={() => router.push(i.href as never)} style={{ flexGrow: 1, flexBasis: 220, marginBottom: 0 }}>
            <Text style={{ fontSize: 24 }}>{i.icon}</Text>
            <Text style={{ fontWeight: '700', fontSize: 16, color: C.text, marginTop: 6 }}>{i.title}</Text>
            <Muted>{i.desc}</Muted>
          </Card>
        ))}
      </View>
    </Screen>
  );
}
