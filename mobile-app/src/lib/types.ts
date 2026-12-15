// Kieu du lieu khop voi DTO (record Java) cua cac service backend.
export type LatLng = { lat: number; lng: number };

export type User = { id: number; email: string; fullName: string; phone: string; role: string; operatorId: number | null };
export type TokenResponse = { accessToken: string; tokenType: string; expiresInSeconds: number; user: User };

export type StopInfo = { id: number; name: string; province: string; address: string; lat: number; lng: number };

export type TripSearchResult = {
  tripId: number; routeId: number; routeName: string; operatorId: number; busType: string; seatCount: number;
  fromStop: number; fromStopName: string; boardAt: string; toStop: number; toStopName: string; arriveAt: string;
  km: number; price: number; serviceFee: number; totalPerSeat: number;
};

export type TripStop = { order: number; stopId: number; name: string; province: string; lat: number; lng: number; kmFromStart: number; eta: string };
export type TripDetail = {
  tripId: number; routeId: number; routeName: string; operatorId: number; busPlate: string; busType: string;
  seatCount: number; departureTime: string; status: string; stops: TripStop[];
};

export type Quote = {
  tripId: number; fromStop: number; toStop: number; km: number; basePrice: number; multiplier: number;
  pricePerSeat: number; reasons: string[]; tripStatus: string; boardAt: string; operatorId: number;
  serviceFeePerSeat: number; totalPerSeat: number; commissionRate: number;
};

export type Seat = { seatNo: number; available: boolean; soldMask: number; heldMask: number };
export type SeatMap = {
  tripId: number; seatCount: number; stopCount: number; fromStop: number; toStop: number;
  segmentMask: number; availableCount: number; seats: Seat[];
};
/** Su kien realtime /topic/trips/{id}/seats (SeatMapChanged, da gop theo lo 200ms). */
export type SeatState = { seatNo: number; soldMask: number; heldMask: number };

export type Booking = {
  id: number; tripId: number; seatNos: number[]; fromStop: number; toStop: number;
  ticketAmount: number; serviceFee: number; amount: number; status: 'PENDING_PAYMENT' | 'CONFIRMED' | 'CANCELLED' | string;
  holdExpiresAt: string | null; ticketCode: string | null; cancelReason: string | null; refundAmount: number | null; createdAt: string;
};
export type Payment = { id: number; bookingId: number; amount: number; status: string; paymentUrl: string; providerTxnId: string | null; createdAt: string };

export type StopEta = { order: number; name: string; remainingKm: number; scheduledAt: string; eta: string; delayMinutes: number | null };
export type Eta = {
  tripId: number; vehicleId: string; lat: number; lng: number; speedKmh: number; kmTraveled: number;
  offRouteKm: number; lastSeen: string; upcoming: StopEta[];
};

export type RideQuote = { distanceKm: number; soloFare: number; poolFare: number; platformFee: number };
export type RideRequest = {
  id: number; status: 'OPEN' | 'MATCHED' | 'EXPIRED' | 'CANCELLED' | string;
  pickupLat: number; pickupLng: number; dropoffLat: number; dropoffLng: number;
  earliestPickup: string; latestPickup: string; passengers: number; distanceKm: number; fare: number;
  poolTripId: number | null; pickupEta: string | null; createdAt: string;
};
export type PoolStop = { requestId: number; type: 'PICKUP' | 'DROPOFF'; lat: number; lng: number; eta: string };
export type PoolTrip = {
  id: number; vehicleId: string; status: string; departAt: string; totalKm: number; totalMinutes: number; riders: number; stops: PoolStop[];
};
export type SimMetrics = {
  requests: number; vehiclesUsed: number; vehiclesSavedPct: number; sharedPct: number; kmSavedPct: number;
  avgDetourPct: number; p95DetourPct: number; avgAddedMinutes: number; computeMillis: number;
};
export type Notification = { id: number; channel: string; type: string; title: string; status: string; createdAt: string };

// ---- Tin nhan realtime (STOMP) ----
export type SeatBatch = { tripId: number; seats: SeatState[] };
export type BookingUpdate = { type: string; bookingId: number; tripId: number; status: string; ticketCode: string | null; reason: string | null };
export type PaymentPush = { bookingId: number; paymentId: number; amount: number; paymentUrl: string };
export type RidePoolMatchedPush = { requestId: number; poolTripId: number; vehicleId: string; pickupEta: string; coRiders: number };
export type VehicleLocation = { tripId: number; vehicleId: string; lat: number; lng: number; speedKmh: number; heading: number; occurredAt: string };

// ---- Quan tri (nha xe / admin) ----
export type Operator = { id: number; name: string; hotline: string; commissionRate: number };
export type RouteStopView = { order: number; stopId: number; name: string; province: string; minutesFromStart: number; kmFromStart: number };
export type RouteView = { id: number; operatorId: number; code: string; name: string; pricePerKm: number; stops: RouteStopView[] };
export type BusView = { id: number; operatorId: number; plate: string; type: string; seatCount: number };
export type ScheduleView = { id: number; routeId: number; routeName: string; busId: number; busPlate: string; departureTime: string; active: boolean };
export type TripAdminView = {
  id: number; routeId: number; routeName: string; operatorId: number; busPlate: string; departureTime: string; seatCount: number; status: string;
};
export type OperatorRevenue = {
  operatorId: number; tickets: number; ticketRevenue: number; serviceFees: number; commission: number;
  operatorPayout: number; retainedFeesFromCancellations: number; platformRevenue: number;
};
export type RevenueReport = { from: string; to: string; operators: OperatorRevenue[]; totalPlatformRevenue: number; totalOperatorPayout: number };
export type NewRouteStop = { stopId: number; minutesFromStart: number; kmFromStart: number };

// ---- Tai xe ----
export type Passenger = { bookingId: number; seatNos: number[]; fromStop: number; toStop: number; ticketCode: string; boardedAt: string | null };
