import { Platform } from 'react-native';
import type { Portal } from './api';

/**
 * 3 app rieng tu 1 ma nguon, chon luc build bang EXPO_PUBLIC_APP_VARIANT (Expo nhung san vao ban build):
 *   customer  Xe Ghep Mien Bac   - khach hang  - iOS, Android, Web
 *   driver    Xe Ghep Tai Xe     - tai xe      - iOS, Android (khong co ban web)
 *   admin     Xe Ghep Quan Tri   - quan tri    - chi Web (khong co app dien thoai)
 */
export type AppKind = 'customer' | 'driver' | 'admin';

const raw = process.env.EXPO_PUBLIC_APP_VARIANT;
export const APP: AppKind = raw === 'driver' || raw === 'admin' ? raw : 'customer';

export const APP_ROLE: Portal = ({ customer: 'CUSTOMER', driver: 'DRIVER', admin: 'ADMIN' } as const)[APP];
export const APP_HOME = ({ customer: '/', driver: '/driver', admin: '/admin' } as const)[APP];
export const APP_NAME = { customer: 'Xe Ghép Miền Bắc', driver: 'Xe Ghép Tài Xế', admin: 'Xe Ghép Quản Trị' }[APP];

const PLATFORMS: Record<AppKind, string[]> = { customer: ['ios', 'android', 'web'], driver: ['ios', 'android'], admin: ['web'] };
/** App nay co chay tren nen tang hien tai khong (tai xe khong co web, quan tri khong co app dien thoai). */
export const PLATFORM_OK = PLATFORMS[APP].includes(Platform.OS);

/** Man hinh (segment dau cua duong dan) thuoc tung app. Mo man cua app khac -> ve trang chu app nay. */
const SCREENS: Record<AppKind, string[]> = {
  customer: ['(customer)', 'search', 'trip', 'booking', 'request', 'track', 'auth/login', 'auth/register'],
  driver: ['driver', 'drive', 'auth/login', 'auth/driver-register'],
  admin: ['admin', 'auth/login'],
};
export function screenAllowed(segments: string[]): boolean {
  if (!segments.length) return true;
  const key = segments[0] === 'auth' ? `auth/${segments[1] ?? ''}` : segments[0];
  return SCREENS[APP].includes(key);
}
