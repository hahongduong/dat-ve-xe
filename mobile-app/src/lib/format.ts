export const vnd = (n: number | null | undefined) =>
  n == null ? '-' : Math.round(Number(n)).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.') + 'đ';
export const vndShort = (n: number) => (n >= 1_000_000 ? (n / 1_000_000).toFixed(n % 1_000_000 ? 1 : 0).replace('.', ',') + 'tr' : Math.round(n / 1000) + 'k');

const pad = (n: number) => (n < 10 ? '0' : '') + n;
export const hhmm = (iso: string | null | undefined) => {
  if (!iso) return '--:--';
  const d = new Date(iso);
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`;
};
export const ddmm = (iso: string) => { const d = new Date(iso); return `${pad(d.getDate())}/${pad(d.getMonth() + 1)}`; };
export const ddmmyyyy = (s: string) => { const d = parseDate(s); return `${pad(d.getDate())}/${pad(d.getMonth() + 1)}/${d.getFullYear()}`; };
/** yyyy-MM-dd theo gio dia phuong. */
export const isoDate = (d: Date) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
/** 'yyyy-MM-dd' -> Date luc 0h gio dia phuong (khong lech mui gio nhu new Date('yyyy-MM-dd')). */
export const parseDate = (s: string) => { const [y, m, d] = s.slice(0, 10).split('-').map(Number); return new Date(y, m - 1, d); };
export const addDays = (d: Date, n: number) => { const x = new Date(d); x.setDate(x.getDate() + n); return x; };
export const today = () => isoDate(new Date());
export const WEEKDAYS = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'];
const WD_FULL = ['Chủ nhật', 'Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7'];
export const dayLabel = (s: string) => {
  const d = parseDate(s);
  const t = parseDate(today());
  const diff = Math.round((d.getTime() - t.getTime()) / 86400000);
  const rel = diff === 0 ? 'Hôm nay' : diff === 1 ? 'Ngày mai' : diff === -1 ? 'Hôm qua' : WD_FULL[d.getDay()];
  return `${rel}, ${pad(d.getDate())}/${pad(d.getMonth() + 1)}`;
};
export const dateTime = (iso: string) => `${hhmm(iso)} ${ddmm(iso)}`;
/** Ket hop ngay 'yyyy-MM-dd' + gio 'HH:mm' (gio dia phuong) -> ISO UTC. */
export const toInstant = (date: string, time: string) => {
  const d = parseDate(date);
  const [h, m] = time.split(':').map(Number);
  d.setHours(h, m, 0, 0);
  return d.toISOString();
};
export const duration = (mins: number) => (mins >= 60 ? `${Math.floor(mins / 60)}g${mins % 60 ? pad(mins % 60) : ''}` : `${mins} phút`);
export const daysMask = (mask: number) => {
  if (mask === 127) return 'Hằng ngày';
  if (mask === 31) return 'Thứ 2 - Thứ 6';
  if (mask === 96) return 'Cuối tuần';
  return WEEKDAYS.filter((_, i) => mask & (1 << i)).join(', ');
};

export const BOOKING_STATUS: Record<string, { label: string; color: string }> = {
  PENDING_PAYMENT: { label: 'Chờ thanh toán', color: '#d97706' },
  CONFIRMED: { label: 'Đã xác nhận', color: '#16a34a' },
  CANCELLED: { label: 'Đã hủy', color: '#64748b' },
};
export const RIDE_STATUS: Record<string, { label: string; color: string }> = {
  WAITING: { label: 'Chờ đón', color: '#d97706' }, PICKED_UP: { label: 'Đã đón', color: '#2563eb' },
  DROPPED_OFF: { label: 'Đã trả', color: '#16a34a' }, NO_SHOW: { label: 'Không đến', color: '#dc2626' },
};
export const TRIP_STATUS: Record<string, { label: string; color: string }> = {
  PLANNED: { label: 'Chưa xác nhận', color: '#64748b' }, OPEN: { label: 'Đang nhận khách', color: '#16a34a' },
  PICKING_UP: { label: 'Đang đón khách', color: '#2563eb' }, RUNNING: { label: 'Đang chạy', color: '#7c3aed' },
  COMPLETED: { label: 'Hoàn thành', color: '#0f766e' }, CANCELLED: { label: 'Đã hủy', color: '#94a3b8' },
};
export const REQUEST_STATUS: Record<string, { label: string; color: string }> = {
  OPEN: { label: 'Đang chờ tài xế nhận', color: '#d97706' }, ACCEPTED: { label: 'Tài xế đã nhận', color: '#16a34a' },
  PICKED_UP: { label: 'Đang chở', color: '#2563eb' }, COMPLETED: { label: 'Hoàn thành', color: '#0f766e' },
  CANCELLED: { label: 'Đã hủy', color: '#64748b' }, EXPIRED: { label: 'Hết hạn, chưa có tài xế', color: '#64748b' },
};
export const CANCEL_REASON: Record<string, string> = {
  USER_CANCELLED: 'Bạn đã hủy', HOLD_EXPIRED: 'Quá hạn thanh toán', PAYMENT_FAILED: 'Thanh toán thất bại',
  SEAT_LOST_AFTER_EXPIRY: 'Ghế đã bị người khác đặt (hoàn tiền)', TRIP_CANCELLED: 'Tài xế hủy chuyến (hoàn toàn bộ tiền nếu đã trả)',
  CUSTOMER_CANCELLED: 'Bạn đã hủy', CUSTOMER_CANCELLED_AFTER_ACCEPT: 'Bạn hủy sau khi tài xế đã nhận', CUSTOMER_NO_SHOW: 'Tài xế báo không gặp khách',
};
export const AMENITY: Record<string, string> = {
  dieu_hoa: 'Điều hòa', wifi: 'Wifi', nuoc: 'Nước uống', sac: 'Sạc điện thoại', cop_rong: 'Cốp rộng',
  thu_cung: 'Nhận thú cưng', hang_hoa: 'Nhận gửi hàng', ghe_tre_em: 'Ghế trẻ em',
};
export const initials = (name: string) => name.split(/\s+/).filter(Boolean).slice(-2).map((w) => w[0]).join('').toUpperCase();
