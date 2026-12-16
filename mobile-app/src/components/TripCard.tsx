import React from 'react';
import { Text, View } from 'react-native';
import { AMENITY, duration, hhmm, initials, vnd } from '../lib/format';
import type { Trip } from '../lib/types';
import { C, R } from './theme';
import { Avatar, Badge, Button, Card, Icon, Muted, Row } from './ui';

const AMENITY_ICON: Record<string, React.ComponentProps<typeof Icon>['name']> = {
  dieu_hoa: 'snow-outline', wifi: 'wifi-outline', nuoc: 'water-outline', sac: 'battery-charging-outline', cop_rong: 'briefcase-outline',
  thu_cung: 'paw-outline', hang_hoa: 'cube-outline', ghe_tre_em: 'happy-outline',
};

/** The chuyen trong ket qua tim kiem: gio, tuyen, tai xe, xe, tien ich, gia, so cho con. */
export function TripCard({ trip, available, passengers, onPress }: { trip: Trip; available?: number; passengers: number; onPress: () => void }) {
  const left = available ?? trip.seatCount;
  const enough = left >= passengers;
  return (
    <Card onPress={enough ? onPress : undefined} style={{ padding: 0, overflow: 'hidden', opacity: enough ? 1 : 0.6 }}>
      <View style={{ padding: 16 }}>
        <Row style={{ alignItems: 'flex-start' }}>
          <View style={{ flex: 1 }}>
            <Row style={{ gap: 10 }}>
              <Text style={{ fontSize: 22, fontWeight: '800', color: C.text }}>{hhmm(trip.departureTime)}</Text>
              <View style={{ flex: 1, maxWidth: 110, flexDirection: 'row', alignItems: 'center' }}>
                <View style={{ width: 7, height: 7, borderRadius: 4, borderWidth: 1.5, borderColor: C.muted }} />
                <View style={{ flex: 1, borderTopWidth: 1.5, borderStyle: 'dashed', borderColor: C.border }} />
                <Text style={{ fontSize: 11.5, color: C.muted, marginHorizontal: 4 }}>{duration(trip.durationMinutes)}</Text>
                <View style={{ flex: 1, borderTopWidth: 1.5, borderStyle: 'dashed', borderColor: C.border }} />
                <Icon name="location" size={12} color={C.accent} />
              </View>
              <Text style={{ fontSize: 16, fontWeight: '700', color: C.sub }}>~{hhmm(trip.arriveAt)}</Text>
            </Row>
            <Muted style={{ marginTop: 4 }}>Đón từ {hhmm(trip.departureTime)} đến {hhmm(trip.pickupUntil)} · {Math.round(trip.distanceKm)} km</Muted>
          </View>
          <View style={{ alignItems: 'flex-end' }}>
            <Text style={{ fontSize: 18, fontWeight: '800', color: C.accent }}>{vnd(trip.seatPrice)}</Text>
            <Muted style={{ fontSize: 12 }}>/ghế</Muted>
          </View>
        </Row>

        <Row style={{ gap: 6, marginTop: 10, flexWrap: 'wrap' }}>
          <Icon name="ellipse" size={8} color={C.primary} />
          <Text numberOfLines={1} style={{ color: C.text, fontSize: 13, flexShrink: 1 }}>{trip.pickupAreas.map((a) => a.areaName).join(' · ')}</Text>
        </Row>
        <Row style={{ gap: 6, marginTop: 4 }}>
          <Icon name="location" size={10} color={C.accent} />
          <Text numberOfLines={1} style={{ color: C.text, fontSize: 13, flexShrink: 1 }}>{trip.dropoffAreas.map((a) => a.areaName).join(' · ')}</Text>
        </Row>

        <Row style={{ gap: 10, marginTop: 12 }}>
          <Avatar text={initials(trip.driverName)} size={36} color={C.driver} />
          <View style={{ flex: 1 }}>
            <Text style={{ fontWeight: '700', color: C.text }}>{trip.driverName}</Text>
            <Muted style={{ fontSize: 12.5 }}>{trip.vehicleTypeLabel}{trip.vehicleModel ? ` · ${trip.vehicleModel}` : ''}{trip.vehicleColor ? ` · ${trip.vehicleColor}` : ''}</Muted>
          </View>
          <Row style={{ gap: 6 }}>
            {trip.amenities.slice(0, 4).map((a) => <Icon key={a} name={AMENITY_ICON[a] ?? 'checkmark'} size={16} color={C.muted} />)}
          </Row>
        </Row>
      </View>
      <Row style={{ backgroundColor: '#f8fafc', borderTopWidth: 1, borderColor: C.line, paddingHorizontal: 16, paddingVertical: 10, gap: 8 }}>
        <Badge label={enough ? `Còn ${left}/${trip.seatCount} chỗ` : left === 0 ? 'Hết chỗ' : `Chỉ còn ${left} chỗ`} color={left === 0 ? C.danger : left <= 2 ? C.warn : C.ok} icon="person" />
        {trip.wholeCarPrice && left === trip.seatCount ? <Badge label={`Bao xe ${vnd(trip.wholeCarPrice)}`} color={C.primary} icon="car" /> : null}
        <View style={{ flex: 1 }} />
        {enough && <Button small title="Chọn chuyến" kind="accent" onPress={onPress} />}
      </Row>
    </Card>
  );
}

export const amenityLabel = (a: string) => AMENITY[a] ?? a;
export { AMENITY_ICON };
export const tripRadius = R.lg;
