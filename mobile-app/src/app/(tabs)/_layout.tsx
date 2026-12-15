import { Redirect, Tabs } from 'expo-router';
import React from 'react';
import { Text } from 'react-native';
import { C } from '../../components/theme';
import { useAuth } from '../../lib/auth';

const icon = (emoji: string) => ({ focused }: { focused: boolean }) =>
  <Text style={{ fontSize: 20, opacity: focused ? 1 : 0.5 }}>{emoji}</Text>;

export default function TabLayout() {
  const { user } = useAuth();
  if (!user) return <Redirect href="/login" />;
  const isStaff = user.role === 'ADMIN' || user.role === 'OPERATOR';
  return (
    <Tabs screenOptions={{ tabBarActiveTintColor: C.primary, headerStyle: { backgroundColor: C.primary },
      headerTintColor: '#fff', headerTitleStyle: { fontWeight: '700' } }}>
      <Tabs.Screen name="index" options={{ title: 'Tìm chuyến', tabBarIcon: icon('🔎') }} />
      <Tabs.Screen name="tickets" options={{ title: 'Vé của tôi', tabBarIcon: icon('🎫') }} />
      <Tabs.Screen name="ride" options={{ title: 'Xe ghép', tabBarIcon: icon('🚗') }} />
      <Tabs.Screen name="admin" options={{
        // Nha xe chi quan ly du lieu nha xe minh (backend loc theo operatorId); chi ADMIN moi la "Quan tri" toan san.
        title: user.role === 'ADMIN' ? 'Quản trị' : 'Nhà xe', tabBarIcon: icon(user.role === 'ADMIN' ? '🛠️' : '🚌'),
        href: isStaff ? undefined : null }} />
      <Tabs.Screen name="account" options={{ title: 'Tài khoản', tabBarIcon: icon('👤') }} />
    </Tabs>
  );
}
