import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import React from 'react';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { C } from '../components/theme';
import { Loading } from '../components/ui';
import { AuthProvider, useAuth } from '../lib/auth';

function Root() {
  const { ready } = useAuth();
  if (!ready) return <Loading />;
  return (
    <Stack screenOptions={{ headerStyle: { backgroundColor: C.primary }, headerTintColor: '#fff', headerTitleStyle: { fontWeight: '700' },
      contentStyle: { backgroundColor: C.bg } }}>
      <Stack.Screen name="(tabs)" options={{ headerShown: false }} />
      <Stack.Screen name="login" options={{ headerShown: false }} />
      <Stack.Screen name="trip/[id]" options={{ title: 'Chọn ghế' }} />
      <Stack.Screen name="booking/[id]" options={{ title: 'Đơn đặt vé' }} />
      <Stack.Screen name="track/[tripId]" options={{ title: 'Theo dõi xe' }} />
      <Stack.Screen name="ride/[id]" options={{ title: 'Chuyến xe ghép' }} />
      <Stack.Screen name="admin/trips" options={{ title: 'Chuyến xe' }} />
      <Stack.Screen name="admin/revenue" options={{ title: 'Doanh thu' }} />
      <Stack.Screen name="admin/routes" options={{ title: 'Tuyến đường' }} />
      <Stack.Screen name="admin/buses" options={{ title: 'Xe' }} />
      <Stack.Screen name="admin/schedules" options={{ title: 'Lịch chạy' }} />
      <Stack.Screen name="admin/stops" options={{ title: 'Điểm dừng' }} />
      <Stack.Screen name="admin/staff" options={{ title: 'Nhân viên' }} />
    </Stack>
  );
}

export default function RootLayout() {
  return (
    <SafeAreaProvider>
      <AuthProvider>
        <StatusBar style="light" />
        <Root />
      </AuthProvider>
    </SafeAreaProvider>
  );
}
