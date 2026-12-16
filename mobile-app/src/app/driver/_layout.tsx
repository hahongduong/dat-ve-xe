import { Redirect, Tabs } from 'expo-router';
import React from 'react';
import { C } from '../../components/theme';
import { Icon, type IconName } from '../../components/ui';
import { HOME, useAuth } from '../../lib/auth';
import { APP, APP_HOME } from '../../lib/variant';

const tab = (title: string, icon: IconName) => ({ title, tabBarIcon: ({ color }: { color: unknown }) => <Icon name={icon} color={String(color)} size={22} /> });

/** Khu TAI XE: chi tai khoan DRIVER. */
export default function DriverLayout() {
  const { user } = useAuth();
  if (APP !== 'driver') return <Redirect href={APP_HOME} />; // khu cua app khac
  if (!user) return <Redirect href={{ pathname: '/auth/login', params: { portal: 'DRIVER' } }} />;
  if (user.role !== 'DRIVER') return <Redirect href={HOME[user.role]} />;
  return (
    <Tabs screenOptions={{ tabBarActiveTintColor: C.driver, tabBarInactiveTintColor: C.muted, headerStyle: { backgroundColor: C.driver },
      headerTintColor: '#fff', headerTitleStyle: { fontWeight: '700' }, tabBarLabelStyle: { fontSize: 11.5, fontWeight: '600' } }}>
      <Tabs.Screen name="index" options={tab('Lịch chạy', 'calendar-outline')} />
      <Tabs.Screen name="requests" options={tab('Khách gọi xe', 'hand-left-outline')} />
      <Tabs.Screen name="fleet" options={tab('Xe & tuyến', 'car-sport-outline')} />
      <Tabs.Screen name="earnings" options={tab('Thu nhập', 'wallet-outline')} />
      <Tabs.Screen name="account" options={tab('Tài khoản', 'person-circle-outline')} />
    </Tabs>
  );
}
