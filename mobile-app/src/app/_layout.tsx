import { router, Stack, useSegments } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import React, { useEffect } from 'react';
import { Text, View } from 'react-native';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { C } from '../components/theme';
import { Icon, Loading } from '../components/ui';
import { AuthProvider, useAuth } from '../lib/auth';
import { APP, APP_HOME, APP_NAME, APP_ROLE, PLATFORM_OK, screenAllowed } from '../lib/variant';

function Root() {
  const { ready, user, logout } = useAuth();
  const segments = useSegments() as string[];
  const allowed = screenAllowed(segments);
  // Moi app chi co 1 vai tro: phien dang nhap cua vai tro khac (vd luu tu ban cu) -> dang xuat.
  useEffect(() => { if (ready && user && user.role !== APP_ROLE) logout(); }, [ready, user, logout]);
  // Man hinh cua app khac (vd /admin tren app khach) -> ve trang chu app nay.
  useEffect(() => { if (ready && !allowed) router.replace(APP_HOME); }, [ready, allowed]);
  if (!ready) return <Loading />;
  return (
    <Stack screenOptions={{ headerStyle: { backgroundColor: C.primary }, headerTintColor: '#fff', headerTitleStyle: { fontWeight: '700' },
      contentStyle: { backgroundColor: C.bg }, headerBackTitle: 'Quay lại' }}>
      {/* 3 khu rieng theo vai tro: khach hang (customer), tai xe (driver), quan tri (admin) */}
      <Stack.Screen name="(customer)" options={{ headerShown: false }} />
      <Stack.Screen name="driver" options={{ headerShown: false }} />
      <Stack.Screen name="admin" options={{ headerShown: false }} />
      <Stack.Screen name="auth/login" options={{ headerShown: false }} />
      <Stack.Screen name="auth/register" options={{ title: 'Đăng ký tài khoản khách hàng' }} />
      <Stack.Screen name="auth/driver-register" options={{ title: 'Đăng ký làm tài xế', headerStyle: { backgroundColor: C.driver } }} />
      <Stack.Screen name="search" options={{ title: 'Chọn chuyến' }} />
      <Stack.Screen name="trip/[id]" options={{ title: 'Đặt chỗ' }} />
      <Stack.Screen name="booking/[id]" options={{ title: 'Chi tiết vé' }} />
      <Stack.Screen name="request/[id]" options={{ title: 'Xe theo yêu cầu' }} />
      <Stack.Screen name="track/[tripId]" options={{ title: 'Theo dõi xe' }} />
      <Stack.Screen name="drive/[id]" options={{ title: 'Chuyến xe', headerStyle: { backgroundColor: C.driver } }} />
    </Stack>
  );
}

/** Tai xe chi dung app dien thoai; quan tri chi dung web. */
function WrongPlatform() {
  const driver = APP === 'driver';
  return (
    <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center', padding: 28, backgroundColor: driver ? C.driver : C.admin }}>
      <Icon name={driver ? 'phone-portrait-outline' : 'desktop-outline'} size={56} color="#fff" />
      <Text style={{ color: '#fff', fontSize: 22, fontWeight: '800', marginTop: 16, textAlign: 'center' }}>{APP_NAME}</Text>
      <Text style={{ color: '#fff', opacity: 0.9, marginTop: 8, textAlign: 'center', maxWidth: 420, lineHeight: 21 }}>
        {driver
          ? 'Ứng dụng tài xế chỉ có trên điện thoại (Android, iPhone) để chia sẻ vị trí, gọi khách và nhận chuyến. Tải app "Xe Ghép Tài Xế" trên CH Play hoặc App Store.'
          : 'Trang quản trị chỉ dùng trên trình duyệt web. Mở trang quản trị trên máy tính để duyệt tài xế và xem thống kê.'}
      </Text>
    </View>
  );
}

export default function RootLayout() {
  if (!PLATFORM_OK) return <SafeAreaProvider><StatusBar style="light" /><WrongPlatform /></SafeAreaProvider>;
  return (
    <SafeAreaProvider>
      <AuthProvider>
        <StatusBar style="light" />
        <Root />
      </AuthProvider>
    </SafeAreaProvider>
  );
}
