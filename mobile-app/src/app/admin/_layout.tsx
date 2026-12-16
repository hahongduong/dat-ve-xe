import { Redirect, Tabs } from 'expo-router';
import React from 'react';
import { C } from '../../components/theme';
import { Icon, type IconName } from '../../components/ui';
import { HOME, useAuth } from '../../lib/auth';
import { APP, APP_HOME } from '../../lib/variant';

const tab = (title: string, icon: IconName) => ({ title, tabBarIcon: ({ color }: { color: unknown }) => <Icon name={icon} color={String(color)} size={22} /> });

/** Khu QUAN TRI: chi tai khoan ADMIN (khong dang ky duoc tu app). */
export default function AdminLayout() {
  const { user } = useAuth();
  if (APP !== 'admin') return <Redirect href={APP_HOME} />; // khu cua app khac
  if (!user) return <Redirect href={{ pathname: '/auth/login', params: { portal: 'ADMIN' } }} />;
  if (user.role !== 'ADMIN') return <Redirect href={HOME[user.role]} />;
  return (
    <Tabs screenOptions={{ tabBarActiveTintColor: C.admin, tabBarInactiveTintColor: C.muted, headerStyle: { backgroundColor: C.admin },
      headerTintColor: '#fff', headerTitleStyle: { fontWeight: '700' }, tabBarLabelStyle: { fontSize: 11.5, fontWeight: '600' } }}>
      <Tabs.Screen name="index" options={tab('Tài xế', 'id-card-outline')} />
      <Tabs.Screen name="operations" options={tab('Vận hành', 'pulse-outline')} />
      <Tabs.Screen name="areas" options={tab('Khu vực', 'map-outline')} />
      <Tabs.Screen name="revenue" options={tab('Thống kê', 'bar-chart-outline')} />
      <Tabs.Screen name="account" options={tab('Tài khoản', 'person-circle-outline')} />
    </Tabs>
  );
}
