// Kieu du lieu khop voi API backend (xe ghep, chi con khach hang / tai xe / quan tri).
export type Role = 'CUSTOMER' | 'DRIVER' | 'ADMIN';

export type User = {
  id: number; email: string; fullName: string; phone: string | null; role: Role; operatorId: number | null;
  status: 'ACTIVE' | 'PENDING' | 'REJECTED' | 'LOCKED'; statusNote: string | null; createdAt: string; lastLoginAt: string | null;
};
export type TokenResponse = { accessToken: string; tokenType: string; expiresInSeconds: number; user: User };

export type Area = { id: number; province: string; name: string; description: string | null; lat: number; lng: number; active: boolean };
export type Option = { code: string; label: string; value: number; note: string | null };
export type Meta = { vehicleTypes: Option[]; licenseClasses: Option[]; amenities: Option[]; provinces: string[] };

export type RouteArea = { areaId: number; areaName: string; province: string; description: string | null; side: 'PICKUP' | 'DROPOFF';
  surcharge: number; lat: number; lng: number };

export type Trip = {
  id: number; tripId: number; routeId: number; routeName: string; originProvince: string; destinationProvince: string;
  driverId: number; driverName: string; driverPhone: string | null;
  vehicleId: number; busPlate: string; busType: string; vehicleTypeLabel: string; vehicleModel: string | null; vehicleColor: string | null;
  amenities: string[]; seatCount: number;
  departureTime: string; pickupUntil: string; arriveAt: string; durationMinutes: number; distanceKm: number;
  seatPrice: number; wholeCarPrice: number | null;
  status: 'PLANNED' | 'OPEN' | 'PICKING_UP' | 'RUNNING' | 'COMPLETED' | 'CANCELLED';
  scheduleId: number | null; note: string | null;
  pickupAreas: RouteArea[]; dropoffAreas: RouteArea[];
  stops: { order: number; name: string; lat: number; lng: number; eta: string }[];
};

export type Booking = {
  id: number; tripId: number; seatNos: number[]; passengers: number; wholeCar: boolean; routeName: string; departureTime: string;
  pickupAreaId: number; pickupAreaName: string; pickupAddress: string;
  dropoffAreaId: number; dropoffAreaName: string; dropoffAddress: string;
  contactName: string; contactPhone: string; note: string | null;
  surcharge: number; ticketAmount: number; serviceFee: number; amount: number;
  paymentMethod: 'CASH' | 'ONLINE'; cashCollected: boolean;
  status: 'PENDING_PAYMENT' | 'CONFIRMED' | 'CANCELLED'; rideStatus: 'WAITING' | 'PICKED_UP' | 'DROPPED_OFF' | 'NO_SHOW';
  holdExpiresAt: string; ticketCode: string | null; cancelReason: string | null; refundAmount: number | null; createdAt: string;
};

export type SeatMap = { tripId: number; seatCount: number; availableCount: number; seats: { seatNo: number; available: boolean }[] };
export type Payment = { id: number; bookingId: number; amount: number; status: string; paymentUrl: string | null };

export type Estimate = { distanceKm: number; suggestedPrice: number; minPrice: number; durationMinutes: number };
export type RideRequest = {
  id: number; status: 'OPEN' | 'ACCEPTED' | 'PICKED_UP' | 'COMPLETED' | 'CANCELLED' | 'EXPIRED';
  contactName: string; contactPhone: string; pickupArea: Area; pickupAddress: string; dropoffArea: Area; dropoffAddress: string;
  departureTime: string; passengers: number; privateCar: boolean; distanceKm: number; price: number; note: string | null;
  driver: { driverId: number; fullName: string; phone: string; plate: string; vehicleType: string; vehicleModel: string; vehicleColor: string | null } | null;
  acceptedAt: string | null; cancelReason: string | null; createdAt: string;
};

export type Vehicle = { id: number; plate: string; type: string; typeLabel: string; seatCount: number; brandModel: string; color: string | null;
  manufactureYear: number | null; status: 'ACTIVE' | 'MAINTENANCE' | 'INACTIVE'; registrationExpiry: string; insuranceExpiry: string;
  amenities: string[]; issue: string | null };
export type VehicleInput = { plate: string; type: string; brandModel: string; color?: string; manufactureYear?: number;
  registrationExpiry: string; insuranceExpiry: string; amenities: string[] };
export type DriverProfile = { id: number; userId: number; fullName: string; phone: string; licenseClass: string; licenseLabel: string;
  licenseNumber: string; licenseExpiry: string; status: 'PENDING' | 'ACTIVE' | 'LOCKED'; commissionRate: number; createdAt: string;
  vehicles: Vehicle[] };
export type RouteView = { id: number; name: string; originProvince: string; destinationProvince: string; distanceKm: number;
  durationMinutes: number; seatPrice: number; wholeCarPrice: number | null; active: boolean; pickupAreas: RouteArea[]; dropoffAreas: RouteArea[] };
export type RouteInput = { originProvince: string; destinationProvince: string; distanceKm: number; durationMinutes: number;
  seatPrice: number; wholeCarPrice: number | null; pickupAreas: { areaId: number; surcharge: number }[];
  dropoffAreas: { areaId: number; surcharge: number }[]; createReturn: boolean };
export type Schedule = { id: number; routeId: number; routeName: string; vehicleId: number; vehiclePlate: string; vehicleType: string;
  departureTime: string; daysOfWeek: number; active: boolean };
export type OffDay = { id: number; vehicleId: number | null; vehiclePlate: string | null; fromDate: string; toDate: string; reason: string | null };
export type PlanDay = { date: string; driverOff: boolean; offReason: string | null; vehiclesOff: string[]; trips: Trip[]; requests: RideRequest[] };

export type DriverRevenue = { driverId: number; bookings: number; passengers: number; noShows: number; gross: number; cash: number;
  online: number; commission: number; driverNet: number; settlement: number };
export type RevenueReport = { from: string; to: string; drivers: DriverRevenue[];
  days: { date: string; bookings: number; passengers: number; gross: number; driverNet: number }[];
  totalGross: number; totalCommission: number; totalDriverNet: number };

export type Eta = { tripId: number; vehicleId: string; lat: number; lng: number; speedKmh: number; kmTraveled: number; lastSeen: string;
  upcoming: { order: number; name: string; remainingKm: number; scheduledAt: string; eta: string; delayMinutes: number | null }[] };
export type VehicleLocation = { tripId: number; vehicleId: string; lat: number; lng: number; speedKmh: number; heading: number; occurredAt: string };

export type DocType = 'LICENSE_FRONT' | 'LICENSE_BACK';
export type DriverDocument = { type: DocType; label: string; contentType: string; sizeBytes: number; uploadedAt: string; dataUrl: string | null };
