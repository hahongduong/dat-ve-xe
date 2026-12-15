export const vnd = (n: number | null | undefined) =>
  n == null ? '-' : Math.round(Number(n)).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.') + 'đ';

const pad = (n: number) => (n < 10 ? '0' : '') + n;
export const hhmm = (iso: string | null | undefined) => {
  if (!iso) return '--:--';
  const d = new Date(iso);
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`;
};
export const ddmm = (iso: string) => {
  const d = new Date(iso);
  return `${pad(d.getDate())}/${pad(d.getMonth() + 1)}`;
};
/** yyyy-MM-dd theo gio dia phuong (tham so ?date= cua API tim chuyen). */
export const isoDate = (d: Date) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
export const minutesBetween = (a: string, b: string) => Math.round((new Date(b).getTime() - new Date(a).getTime()) / 60000);
export const duration = (mins: number) => (mins >= 60 ? `${Math.floor(mins / 60)}g${pad(mins % 60)}` : `${mins} phút`);

export const BOOKING_STATUS: Record<string, { label: string; color: string }> = {
  PENDING_PAYMENT: { label: 'Chờ thanh toán', color: '#d97706' },
  CONFIRMED: { label: 'Đã xuất vé', color: '#16a34a' },
  CANCELLED: { label: 'Đã hủy', color: '#6b7280' },
};
export const RIDE_STATUS: Record<string, { label: string; color: string }> = {
  OPEN: { label: 'Đang tìm xe', color: '#d97706' },
  MATCHED: { label: 'Đã ghép xe', color: '#16a34a' },
  EXPIRED: { label: 'Hết hạn', color: '#6b7280' },
  CANCELLED: { label: 'Đã hủy', color: '#6b7280' },
};
export const CANCEL_REASON: Record<string, string> = {
  USER_CANCELLED: 'Bạn đã hủy', HOLD_EXPIRED: 'Quá hạn thanh toán', PAYMENT_FAILED: 'Thanh toán thất bại',
  SEAT_LOST: 'Ghế đã bị người khác mua', SEAT_LOST_AFTER_EXPIRY: 'Ghế đã bị người khác mua', TRIP_CANCELLED: 'Nhà xe hủy chuyến (hoàn toàn bộ tiền)',
};
