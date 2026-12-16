import { getApiUrl } from './config';
import type * as T from './types';

let token: string | null = null;
export const setToken = (t: string | null) => { token = t; };
export const getToken = () => token;

export class ApiError extends Error {
  constructor(public status: number, public code: string, message: string, public fields: Record<string, string> = {}) { super(message); }
}

async function request<R>(method: string, path: string, body?: unknown, headers: Record<string, string> = {}): Promise<R> {
  let res: Response;
  try {
    res = await fetch(getApiUrl() + path, {
      method,
      headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}), ...headers },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, 'NETWORK', `Không kết nối được máy chủ ${getApiUrl()}`);
  }
  if (res.status === 204) return undefined as R;
  const text = await res.text();
  let data: any;
  try { data = text ? JSON.parse(text) : undefined; } catch { data = undefined; }
  if (!res.ok) {
    if (res.status === 429 && !data?.message) throw new ApiError(429, 'RATE_LIMIT', 'Bạn thao tác quá nhanh. Vui lòng đợi vài giây rồi thử lại.');
    if (res.status === 401 && !data?.message) throw new ApiError(401, 'UNAUTHORIZED', 'Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.');
    throw new ApiError(res.status, data?.code ?? 'HTTP_' + res.status, data?.message ?? `Lỗi máy chủ (${res.status})`, data?.fields ?? {});
  }
  return data as R;
}

export const qs = (p: Record<string, string | number | boolean | undefined | null>) =>
  '?' + Object.entries(p).filter(([, v]) => v !== undefined && v !== null && v !== '')
    .map(([k, v]) => `${k}=${encodeURIComponent(String(v))}`).join('&');

/** Moi lan bam "Dat cho" tao 1 khoa -> bam 2 lan / mang chap chon cung chi tao 1 don. */
export const newIdempotencyKey = () => `app-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;

export type Portal = 'CUSTOMER' | 'DRIVER' | 'ADMIN';
export type CreateBooking = { tripId: number; pickupAreaId: number; pickupAddress: string; dropoffAreaId: number; dropoffAddress: string;
  seats: number; seatNos?: number[]; wholeCar: boolean; paymentMethod: 'CASH' | 'ONLINE'; contactName: string; contactPhone: string; note?: string };
export type CreateRideRequest = { pickupAreaId: number; pickupAddress: string; dropoffAreaId: number; dropoffAddress: string;
  departureTime: string; passengers: number; privateCar: boolean; price: number; note?: string; contactName: string; contactPhone: string };
export type DriverRegister = { email: string; password: string; fullName: string; phone: string; licenseClass: string; licenseNumber: string;
  licenseExpiry: string; vehicle: T.VehicleInput; commitment: boolean };

export const api = {
  // ---- tai khoan ----
  login: (login: string, password: string, portal: Portal) => request<T.TokenResponse>('POST', '/api/auth/login', { login, password, portal }),
  register: (r: { email: string; password: string; fullName: string; phone: string }) => request<T.TokenResponse>('POST', '/api/auth/register', r),
  registerDriver: (r: DriverRegister) => request<T.TokenResponse>('POST', '/api/auth/register/driver', r),
  me: () => request<T.User>('GET', '/api/users/me'),

  // ---- danh muc ----
  meta: () => request<T.Meta>('GET', '/api/meta'),
  areas: () => request<T.Area[]>('GET', '/api/areas'),

  // ---- khach: tim & dat cho ----
  search: (p: { pickupProvince?: string; pickupAreaId?: number; dropoffProvince?: string; dropoffAreaId?: number; date: string; time?: string }) =>
    request<T.Trip[]>('GET', '/api/trips/search' + qs(p)),
  trip: (id: number) => request<T.Trip>('GET', `/api/trips/${id}`),
  availability: (tripIds: number[]) =>
    tripIds.length ? request<{ available: Record<string, number> }>('GET', '/api/bookings/availability' + qs({ tripIds: tripIds.join(',') }))
      : Promise.resolve({ available: {} as Record<string, number> }),
  seatMap: (tripId: number) => request<T.SeatMap>('GET', `/api/bookings/trips/${tripId}/seats`),
  book: (b: CreateBooking, key: string) => request<T.Booking>('POST', '/api/bookings', b, { 'Idempotency-Key': key }),
  myBookings: () => request<T.Booking[]>('GET', '/api/bookings/my'),
  booking: (id: number) => request<T.Booking>('GET', `/api/bookings/${id}`),
  cancelBooking: (id: number) => request<T.Booking>('POST', `/api/bookings/${id}/cancel`),
  payment: (bookingId: number) => request<T.Payment>('GET', `/api/payments/booking/${bookingId}`),

  // ---- khach: dat xe theo yeu cau ----
  estimate: (p: { pickupAreaId: number; dropoffAreaId: number; passengers: number; privateCar: boolean; date?: string }) =>
    request<T.Estimate>('GET', '/api/ride-requests/estimate' + qs(p)),
  createRequest: (r: CreateRideRequest) => request<T.RideRequest>('POST', '/api/ride-requests', r),
  myRequests: () => request<T.RideRequest[]>('GET', '/api/ride-requests/my'),
  request: (id: number) => request<T.RideRequest>('GET', `/api/ride-requests/${id}`),
  cancelRequest: (id: number) => request<T.RideRequest>('POST', `/api/ride-requests/${id}/cancel`),

  // ---- theo doi xe ----
  eta: (tripId: number) => request<T.Eta>('GET', `/api/tracking/trips/${tripId}/eta`),
  startSim: (tripId: number) => request<unknown>('POST', `/api/tracking/simulate/${tripId}` + qs({ speedup: 30 })),
  stopSim: (tripId: number) => request<unknown>('DELETE', `/api/tracking/simulate/${tripId}`),
  sendLocation: (l: { tripId: number; vehicleId: string; lat: number; lng: number; speedKmh: number; heading: number; recordedAt: string }) =>
    request<{ accepted: boolean }>('POST', '/api/tracking/locations', l),

  // ---- tai xe ----
  driver: {
    me: () => request<T.DriverProfile>('GET', '/api/driver/me'),
    documents: () => request<T.DriverDocument[]>('GET', '/api/driver/documents'),
    uploadDocument: (type: T.DocType, data: string) => request<T.DriverDocument>('PUT', `/api/driver/documents/${type}`, { contentType: 'image/jpeg', data }),
    addVehicle: (v: T.VehicleInput) => request<T.Vehicle>('POST', '/api/driver/vehicles', v),
    vehicleStatus: (id: number, status: string) => request<T.Vehicle>('POST', `/api/driver/vehicles/${id}/status`, { status }),
    routes: () => request<T.RouteView[]>('GET', '/api/driver/routes'),
    createRoute: (r: T.RouteInput) => request<T.RouteView[]>('POST', '/api/driver/routes', r),
    updateRoute: (id: number, r: T.RouteInput) => request<T.RouteView>('PUT', `/api/driver/routes/${id}`, r),
    routeActive: (id: number, value: boolean) => request<T.RouteView>('POST', `/api/driver/routes/${id}/active` + qs({ value })),
    schedules: () => request<T.Schedule[]>('GET', '/api/driver/schedules'),
    createSchedule: (s: { routeId: number; vehicleId: number; departureTime: string; daysOfWeek: number }) =>
      request<T.Schedule>('POST', '/api/driver/schedules', s),
    scheduleActive: (id: number, value: boolean) => request<T.Schedule>('POST', `/api/driver/schedules/${id}/active` + qs({ value })),
    offDays: () => request<T.OffDay[]>('GET', '/api/driver/off-days'),
    addOffDay: (o: { vehicleId: number | null; fromDate: string; toDate: string; reason: string }) =>
      request<{ offDay: T.OffDay; removedPlanned: number; cancelledOpen: number }>('POST', '/api/driver/off-days', o),
    deleteOffDay: (id: number) => request<void>('DELETE', `/api/driver/off-days/${id}`),
    plan: (from: string, to: string) => request<T.PlanDay[]>('GET', '/api/driver/plan' + qs({ from, to })),
    trip: (id: number) => request<T.Trip>('GET', `/api/driver/trips/${id}`),
    createTrip: (t: { routeId: number; vehicleId: number; departureTime: string; seatPrice?: number; note?: string; confirmNow: boolean }) =>
      request<T.Trip>('POST', '/api/driver/trips', t),
    updateTrip: (id: number, t: { vehicleId?: number; seatPrice?: number; wholeCarPrice?: number; note?: string }) =>
      request<T.Trip>('PATCH', `/api/driver/trips/${id}`, t),
    confirm: (id: number) => request<T.Trip>('POST', `/api/driver/trips/${id}/confirm`),
    status: (id: number, value: string) => request<T.Trip>('POST', `/api/driver/trips/${id}/status` + qs({ value })),
    cancelTrip: (id: number, reason: string) => request<T.Trip>('POST', `/api/driver/trips/${id}/cancel`, { reason }),
    passengers: (tripId: number) => request<T.Booking[]>('GET', `/api/bookings/manage/trips/${tripId}/passengers`),
    rideStatus: (tripId: number, bookingId: number, status: string) =>
      request<T.Booking>('POST', `/api/bookings/manage/trips/${tripId}/passengers/${bookingId}/ride-status`, { status }),
    cashCollected: (tripId: number, bookingId: number) =>
      request<T.Booking>('POST', `/api/bookings/manage/trips/${tripId}/passengers/${bookingId}/cash-collected`),
    openRequests: (province?: string) => request<T.RideRequest[]>('GET', '/api/driver/requests/open' + qs({ province })),
    accept: (id: number, vehicleId: number) => request<T.RideRequest>('POST', `/api/driver/requests/${id}/accept`, { vehicleId }),
    requestAction: (id: number, action: 'picked_up' | 'completed' | 'no_show' | 'release') =>
      request<T.RideRequest>('POST', `/api/driver/requests/${id}/${action}`),
  },

  // ---- bao cao (tai xe: cua minh; quan tri: toan san) ----
  revenue: (from: string, to: string) => request<T.RevenueReport>('GET', '/api/bookings/reports/revenue' + qs({ from, to })),

  // ---- quan tri ----
  admin: {
    users: (role?: string, status?: string) => request<T.User[]>('GET', '/api/users' + qs({ role, status })),
    setUserStatus: (id: number, status: 'ACTIVE' | 'LOCKED' | 'REJECTED', note?: string) =>
      request<T.User>('POST', `/api/users/${id}/status`, { status, note }),
    drivers: (status?: string) => request<T.DriverProfile[]>('GET', '/api/admin/drivers' + qs({ status })),
    driverDocuments: (driverId: number) => request<T.DriverDocument[]>('GET', `/api/admin/drivers/${driverId}/documents`),
    areas: () => request<T.Area[]>('GET', '/api/admin/areas'),
    createArea: (a: Omit<T.Area, 'id' | 'active'> & { active?: boolean }) => request<T.Area>('POST', '/api/admin/areas', a),
    updateArea: (id: number, a: Omit<T.Area, 'id'>) => request<T.Area>('PUT', `/api/admin/areas/${id}`, a),
    trips: (date: string) => request<T.Trip[]>('GET', '/api/admin/trips' + qs({ date })),
    requests: (date: string) => request<T.RideRequest[]>('GET', '/api/admin/requests' + qs({ date })),
    cancelTrip: (id: number, reason: string) => request<T.Trip>('POST', `/api/admin/trips/${id}/cancel`, { reason }),
  },
};
