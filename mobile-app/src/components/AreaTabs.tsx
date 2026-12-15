// Thanh tab rieng cho tung giao dien (khach hang / nha xe / quan tri), co chan vao nham khu.
import { Redirect, Tabs } from 'expo-router';
import React from 'react';
import { Text } from 'react-native';
import { areaOf, HOME, useAuth, type AppArea } from '../lib/auth';
import { C } from './theme';

export const tabIcon = (emoji: string) => ({ focused }: { focused: boolean }) =>
  <Text style={{ fontSize: 20, opacity: focused ? 1 : 0.5 }}>{emoji}</Text>;

export type TabDef = { name: string; title: string; icon: string };

/** Nhan loai tai khoan o goc phai tieu de: vai tro lay tu tai khoan (server cap), nguoi dung khong tu chon. */
const AREA_LABEL: Record<AppArea, string> = { customer: 'Khách hàng', operator: 'Nhà xe', driver: 'Tài xế', admin: 'Quản trị' };
const AreaBadge = ({ area }: { area: AppArea }) => (
  <Text style={{ color: '#fff', fontWeight: '700', fontSize: 12, marginRight: 14, paddingHorizontal: 8, paddingVertical: 3,
    borderRadius: 99, borderWidth: 1, borderColor: 'rgba(255,255,255,0.6)', overflow: 'hidden' }}>{AREA_LABEL[area]}</Text>
);

export function AreaTabs({ area, color, tabs }: { area: AppArea; color: string; tabs: TabDef[] }) {
  const { user } = useAuth();
  if (!user) return <Redirect href="/login" />;
  // Sai vai tro -> ve dung giao dien cua minh (backend van tu kiem tra quyen o moi API)
  const mine = areaOf(user.role);
  if (mine !== area) return <Redirect href={HOME[mine]} />;
  return (
    <Tabs screenOptions={{ tabBarActiveTintColor: color, headerStyle: { backgroundColor: color },
      headerTintColor: '#fff', headerTitleStyle: { fontWeight: '700' }, sceneStyle: { backgroundColor: C.bg },
      headerRight: () => <AreaBadge area={area} /> }}>
      {tabs.map((t) => <Tabs.Screen key={t.name} name={t.name} options={{ title: t.title, tabBarIcon: tabIcon(t.icon) }} />)}
    </Tabs>
  );
}
