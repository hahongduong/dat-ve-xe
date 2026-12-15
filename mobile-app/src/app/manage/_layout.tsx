import { Redirect, Stack } from 'expo-router';
import React from 'react';
import { C } from '../../components/theme';
import { areaOf, HOME, useAuth } from '../../lib/auth';

/** Man hinh chi tiet cua NHA XE (tuyen, xe, lich chay). Vai tro khac vao day se bi chuyen ve giao dien cua minh. */
export default function ManageStack() {
  const { user } = useAuth();
  if (!user) return <Redirect href="/login" />;
  if (areaOf(user.role) !== 'operator') return <Redirect href={HOME[areaOf(user.role)]} />;
  return (
    <Stack screenOptions={{ headerStyle: { backgroundColor: C.operator }, headerTintColor: '#fff',
      headerTitleStyle: { fontWeight: '700' }, contentStyle: { backgroundColor: C.bg } }}>
      <Stack.Screen name="routes" options={{ title: 'Tuyến đường' }} />
      <Stack.Screen name="buses" options={{ title: 'Xe' }} />
      <Stack.Screen name="schedules" options={{ title: 'Lịch chạy' }} />
    </Stack>
  );
}
