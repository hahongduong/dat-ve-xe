import { Redirect, Tabs } from 'expo-router';
import React from 'react';
import { C } from '../../components/theme';
import { Icon, type IconName } from '../../components/ui';
import { HOME, useAuth } from '../../lib/auth';
import { APP, APP_HOME } from '../../lib/variant';

const tab = (title: string, icon: IconName, header = true) => ({
  title, headerShown: header, tabBarIcon: ({ color }: { color: unknown }) => <Icon name={icon} color={String(color)} size={22} />,
});

/** Khu KHACH HANG (xem va tim chuyen khong can dang nhap; dat cho can dang nhap cong khach). */
export default function CustomerLayout() {
  const { user } = useAuth();
  if (APP !== 'customer') return <Redirect href={APP_HOME} />; // khu cua app khac
  if (user && user.role !== 'CUSTOMER') return <Redirect href={HOME[user.role]} />;
  return (
    <Tabs screenOptions={{ tabBarActiveTintColor: C.primary, tabBarInactiveTintColor: C.muted, headerStyle: { backgroundColor: C.primary },
      headerTintColor: '#fff', headerTitleStyle: { fontWeight: '700' }, tabBarLabelStyle: { fontSize: 11.5, fontWeight: '600' } }}>
      <Tabs.Screen name="index" options={tab('Tìm chuyến', 'search', false)} />
      <Tabs.Screen name="requests" options={tab('Xe theo yêu cầu', 'navigate-circle-outline')} />
      <Tabs.Screen name="trips" options={tab('Chuyến của tôi', 'ticket-outline')} />
      <Tabs.Screen name="account" options={tab('Tài khoản', 'person-circle-outline')} />
    </Tabs>
  );
}
