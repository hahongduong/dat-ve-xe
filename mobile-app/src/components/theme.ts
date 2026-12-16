import { Platform } from 'react-native';

/** Bang mau: xanh dam tin cay (dat xe) + cam lam nut hanh dong chinh, nen xam nhat de the trang noi bat. */
export const C = {
  primary: '#1557d6', primaryDark: '#0e3f9e', primarySoft: '#e8f0ff',
  accent: '#f26b1d', accentSoft: '#fff1e8',
  driver: '#0f766e', driverSoft: '#e6f6f4', admin: '#1e293b', adminSoft: '#eef2f7',
  ok: '#15a34a', okSoft: '#e8f7ee', warn: '#d97706', warnSoft: '#fff7e6', danger: '#dc2626', dangerSoft: '#fdecec',
  bg: '#f2f4f8', card: '#ffffff', text: '#101828', sub: '#475467', muted: '#8a94a6', border: '#e4e7ec', line: '#f0f2f5',
  seatFree: '#ffffff', seatTaken: '#d0d5dd', seatMine: '#1557d6',
};
export const R = { sm: 8, md: 12, lg: 16, xl: 22 };
export const shadow = Platform.select({
  web: { boxShadow: '0 1px 2px rgba(16,24,40,.06), 0 1px 3px rgba(16,24,40,.08)' } as object,
  default: { shadowColor: '#101828', shadowOpacity: 0.08, shadowRadius: 6, shadowOffset: { width: 0, height: 2 }, elevation: 2 },
});
