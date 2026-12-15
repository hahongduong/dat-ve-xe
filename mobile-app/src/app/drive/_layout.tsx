import { Redirect, Stack } from 'expo-router';
import React from 'react';
import { C } from '../../components/theme';
import { areaOf, HOME, useAuth } from '../../lib/auth';

/** Man hinh chay chuyen cua TAI XE. Vai tro khac vao day se bi chuyen ve giao dien cua minh. */
export default function DriveStack() {
  const { user } = useAuth();
  if (!user) return <Redirect href="/login" />;
  if (areaOf(user.role) !== 'driver') return <Redirect href={HOME[areaOf(user.role)]} />;
  return (
    <Stack screenOptions={{ headerStyle: { backgroundColor: C.driver }, headerTintColor: '#fff',
      headerTitleStyle: { fontWeight: '700' }, contentStyle: { backgroundColor: C.bg } }}>
      <Stack.Screen name="[tripId]" options={{ title: 'Chạy chuyến' }} />
    </Stack>
  );
}
