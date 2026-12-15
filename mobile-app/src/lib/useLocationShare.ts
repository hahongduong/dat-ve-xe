import * as Location from 'expo-location';
import { useEffect, useRef, useState } from 'react';
import { api } from './api';

/**
 * Tai xe chia se vi tri that cua dien thoai (web: GPS cua trinh duyet) cho chuyen dang chay.
 * Moi lan vi tri doi (>= 20 m hoac 5 giay) -> POST /api/tracking/locations -> khach thay xe di tren ban do.
 */
export function useLocationShare(tripId: number, vehicleId: string | undefined) {
  const [sharing, setSharing] = useState(false);
  const [lastSent, setLastSent] = useState<Date | null>(null);
  const [error, setError] = useState<string | null>(null);
  const sub = useRef<Location.LocationSubscription | null>(null);

  const stop = () => { sub.current?.remove(); sub.current = null; setSharing(false); };

  const start = async () => {
    if (!vehicleId) return;
    setError(null);
    const perm = await Location.requestForegroundPermissionsAsync();
    if (perm.status !== 'granted') { setError('Chưa được cấp quyền vị trí. Hãy cho phép trong cài đặt.'); return; }
    sub.current = await Location.watchPositionAsync(
      { accuracy: Location.Accuracy.High, timeInterval: 5000, distanceInterval: 20 },
      (p) => {
        api.sendLocation({
          tripId, vehicleId, lat: p.coords.latitude, lng: p.coords.longitude,
          speedKmh: Math.max(0, (p.coords.speed ?? 0) * 3.6), heading: p.coords.heading ?? 0,
          recordedAt: new Date(p.timestamp).toISOString(),
        }).then(() => { setLastSent(new Date()); setError(null); })
          .catch((e: Error) => setError(e.message));
      },
    );
    setSharing(true);
  };

  useEffect(() => stop, []); // roi man hinh -> dung gui vi tri
  return { sharing, lastSent, error, start, stop };
}
