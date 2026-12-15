import { getApiUrl } from './config';
import type * as T from './types';

let token: string | null = null;
export const setToken = (t: string | null) => { token = t; };
export const getToken = () => token;

export class ApiError extends Error {
  constructor(public status: number, public code: string, message: string) { super(message); }
}

async function request<R>(method: string, path: string, body?: unknown, headers: Record<string, string> = {}): Promise<R> {
  let res: Response;
  try {
    res = await fetch(getApiUrl() + path, {
      method,
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...headers,
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, 'NETWORK', `Khong ket noi duoc may chu ${getApiUrl()}`);
  }
  if (res.status === 204) return undefined as R;
  const text = await res.text();
  const data = text ? JSON.parse(text) : undefined;
  if (!res.ok) {
    throw new ApiError(res.status, data?.code ?? 'HTTP_' + res.status, data?.message ?? `Loi ${res.status}`);
  }
  return data as R;
}

const qs = (p: Record<string, string | number | undefined>) =>
  '?' + Object.entries(p).filter(([, v]) => v !== undefined).map(([k, v]) => `${k}=${encodeURIComponent(String(v))}`).join('&');

/** Moi lan bam "Dat ve" tao 1 khoa -> bam 2 lan / mang chap chon cung chi tao 1 don. */
export const newIdempotencyKey = () => `app-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;

export const api = {
  login: (email: string, password: string) => request<T.TokenResponse>('POST', '/api/auth/login', { email, password }),
  register: (r: { email: string; password: string; fullName: string; phone: string }) =>
    request<T.TokenResponse>('POST', '/api/auth/register', r),
  me: () => request<T.User>('GET', '/api/users/me'),

  stops: () => request<T.StopInfo[]>('GET', '/api/stops'),
  search: (fromProvince: string, toProvince: string, date: string) =>
    request<T.TripSearchResult[]>('GET', '/api/trips/search' + qs({ fromProvince, toProvince, date })),
  trip: (id: number) => request<T.TripDetail>('GET', `/api/trips/${id}`),
  quote: (id: number, from: number, to: number) => request<T.Quote>('GET', `/api/trips/${id}/quote` + qs({ from, to })),

  seatMap: (tripId: number, from: number, to: number) =>
    request<T.SeatMap>('GET', `/api/bookings/trips/${tripId}/seats` + qs({ from, to })),
  book: (b: { tripId: number; seatNos: number[]; fromStop: number; toStop: number }, key: string) =>
    request<T.Booking>('POST', '/api/bookings', b, { 'Idempotency-Key': key }),
  myBookings: () => request<T.Booking[]>('GET', '/api/bookings/my'),
  booking: (id: number) => request<T.Booking>('GET', `/api/bookings/${id}`),
  cancelBooking: (id: number) => request<T.Booking>('POST', `/api/bookings/${id}/cancel`),
  payment: (bookingId: number) => request<T.Payment>('GET', `/api/payments/booking/${bookingId}`),

  eta: (tripId: number) => request<T.Eta>('GET', `/api/tracking/trips/${tripId}/eta`),
  startSim: (tripId: number) => request<unknown>('POST', `/api/tracking/simulate/${tripId}` + qs({ speedup: 30 })),
  stopSim: (tripId: number) => request<unknown>('DELETE', `/api/tracking/simulate/${tripId}`),

  rideQuote: (a: T.LatLng, b: T.LatLng, passengers = 1) =>
    request<T.RideQuote>('GET', '/api/ridepool/quote' + qs({
      pickupLat: a.lat, pickupLng: a.lng, dropoffLat: b.lat, dropoffLng: b.lng, passengers })),
  requestRide: (a: T.LatLng, b: T.LatLng, passengers: number) =>
    request<T.RideRequest>('POST', '/api/ridepool/requests', {
      pickupLat: a.lat, pickupLng: a.lng, dropoffLat: b.lat, dropoffLng: b.lng, passengers }),
  myRides: () => request<T.RideRequest[]>('GET', '/api/ridepool/requests/my'),
  ride: (id: number) => request<T.RideRequest>('GET', `/api/ridepool/requests/${id}`),
  cancelRide: (id: number) => request<T.RideRequest>('POST', `/api/ridepool/requests/${id}/cancel`),
  poolTrip: (id: number) => request<T.PoolTrip>('GET', `/api/ridepool/trips/${id}`),
  matchNow: () => request<unknown>('POST', '/api/ridepool/match-now'),
  compare: () => request<Record<string, T.SimMetrics>>('GET', '/api/ridepool/simulate/compare' + qs({ requests: 500, windowMinutes: 60 })),

  notifications: () => request<T.Notification[]>('GET', '/api/notifications/my'),

  // ---- Quan tri: OPERATOR thay nha xe minh, ADMIN thay toan san ----
  operators: () => request<T.Operator[]>('GET', '/api/operators'),
  adminTrips: (date: string) => request<T.TripAdminView[]>('GET', '/api/manage/trips' + qs({ date })),
  cancelTrip: (id: number) => request<void>('POST', `/api/trips/${id}/cancel`),
  adminRoutes: () => request<T.RouteView[]>('GET', '/api/manage/routes'),
  createRoute: (r: { code: string; name: string; pricePerKm: number; stops: T.NewRouteStop[] }) =>
    request<{ id: number }>('POST', '/api/routes', r),
  adminBuses: () => request<T.BusView[]>('GET', '/api/manage/buses'),
  createBus: (b: { plate: string; type: string; seatCount: number }) => request<{ id: number }>('POST', '/api/buses', b),
  adminSchedules: () => request<T.ScheduleView[]>('GET', '/api/manage/schedules'),
  createSchedule: (s: { routeId: number; busId: number; departureTime: string }) =>
    request<{ id: number }>('POST', '/api/schedules', s),
  setScheduleActive: (id: number, value: boolean) =>
    request<T.ScheduleView>('POST', `/api/manage/schedules/${id}/active` + qs({ value: String(value) })),
  createStop: (s: { name: string; province: string; address: string; lat: number; lng: number }) =>
    request<{ id: number }>('POST', '/api/stops', s),
  revenue: (from: string, to: string) => request<T.RevenueReport>('GET', '/api/bookings/reports/revenue' + qs({ from, to })),
  staff: () => request<T.User[]>('GET', '/api/users'),

  // ---- Tai xe (va nhan vien cung nha xe) ----
  passengers: (tripId: number) => request<T.Passenger[]>('GET', `/api/bookings/manage/trips/${tripId}/passengers`),
  checkIn: (tripId: number, ticketCode: string) =>
    request<T.Passenger>('POST', `/api/bookings/manage/trips/${tripId}/check-in`, { ticketCode }),
  sendLocation: (l: { tripId: number; vehicleId: string; lat: number; lng: number; speedKmh: number; heading: number; recordedAt: string }) =>
    request<{ accepted: boolean }>('POST', '/api/tracking/locations', l),
  createStaff: (u: { email: string; password: string; fullName: string; phone: string; role: string; operatorId: number | null }) =>
    request<T.User>('POST', '/api/users', u),
};
