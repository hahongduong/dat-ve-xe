import { router, useLocalSearchParams } from 'expo-router';
import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Pressable, Text, View } from 'react-native';
import { SeatMap } from '../../components/SeatMap';
import { Select } from '../../components/Select';
import { Stepper } from '../../components/Stepper';
import { C, R } from '../../components/theme';
import { AMENITY_ICON, amenityLabel } from '../../components/TripCard';
import { Avatar, BottomBar, Button, Card, Divider, ErrorText, Field, Icon, KV, Loading, Muted, Notice, Row, Screen, Segmented, Title } from '../../components/ui';
import { api, ApiError, newIdempotencyKey } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { useLoad } from '../../lib/data';
import { dayLabel, duration, hhmm, initials, isoDate, vnd } from '../../lib/format';

type Mode = 'shared' | 'whole';

export default function BookTrip() {
  const p = useLocalSearchParams<{ id: string; passengers?: string; pickupAreaId?: string; dropoffAreaId?: string }>();
  const id = Number(p.id);
  const { user } = useAuth();
  const { data, error: loadErr, reload } = useLoad(async () => {
    const [trip, seats] = await Promise.all([api.trip(id), api.seatMap(id)]);
    return { trip, seats };
  }, [id]);
  const trip = data?.trip;
  const taken = useMemo(() => new Set((data?.seats.seats ?? []).filter((s) => !s.available).map((s) => s.seatNo)), [data]);
  const free = trip ? (data?.seats.availableCount ?? -1) < 0 ? trip.seatCount : data!.seats.availableCount : 0;

  const [mode, setMode] = useState<Mode>('shared');
  const [pax, setPax] = useState(Number(p.passengers ?? 1));
  const [pickSeats, setPickSeats] = useState(false);
  const [seats, setSeats] = useState<number[]>([]);
  const [pickup, setPickup] = useState<number | null>(p.pickupAreaId ? Number(p.pickupAreaId) : null);
  const [dropoff, setDropoff] = useState<number | null>(p.dropoffAreaId ? Number(p.dropoffAreaId) : null);
  const [pickAddr, setPickAddr] = useState('');
  const [dropAddr, setDropAddr] = useState('');
  const [name, setName] = useState(user?.fullName ?? '');
  const [phone, setPhone] = useState(user?.phone ?? '');
  const [note, setNote] = useState('');
  const [pay, setPay] = useState<'CASH' | 'ONLINE'>('CASH');
  const [errs, setErrs] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const key = useRef(newIdempotencyKey());

  useEffect(() => {
    if (!trip) return;
    // khu vuc tu trang tim kiem khong thuoc chuyen -> bo chon; chi 1 khu vuc -> chon san
    if (pickup && !trip.pickupAreas.some((a) => a.areaId === pickup)) setPickup(null);
    if (dropoff && !trip.dropoffAreas.some((a) => a.areaId === dropoff)) setDropoff(null);
    if (!pickup && trip.pickupAreas.length === 1) setPickup(trip.pickupAreas[0].areaId);
    if (!dropoff && trip.dropoffAreas.length === 1) setDropoff(trip.dropoffAreas[0].areaId);
    if (pax > free && free > 0) setPax(free);
  }, [trip]);
  useEffect(() => { if (seats.length > pax) setSeats(seats.slice(0, pax)); }, [pax]);

  if (!trip) return loadErr ? <Screen><ErrorText error={loadErr} /></Screen> : <Loading />;

  const canWhole = !!trip.wholeCarPrice && free === trip.seatCount;
  const pa = trip.pickupAreas.find((a) => a.areaId === pickup);
  const da = trip.dropoffAreas.find((a) => a.areaId === dropoff);
  const surcharge = (pa?.surcharge ?? 0) + (da?.surcharge ?? 0);
  const n = mode === 'whole' ? trip.seatCount : pax;
  const base = mode === 'whole' ? trip.wholeCarPrice! : trip.seatPrice * pax;
  const total = base + surcharge;
  const bookable = trip.status === 'OPEN' && new Date(trip.departureTime) > new Date();

  const toggleSeat = (s: number) => setSeats(seats.includes(s) ? seats.filter((x) => x !== s) : seats.length >= pax ? [...seats.slice(1), s] : [...seats, s]);

  const submit = async () => {
    if (!user) { router.push({ pathname: '/auth/login', params: { portal: 'CUSTOMER', next: `/trip/${id}` } }); return; }
    const e: Record<string, string> = {};
    if (!pickup) e.pickup = 'Chọn khu vực đón';
    if (!dropoff) e.dropoff = 'Chọn khu vực trả';
    if (pickAddr.trim().length < 5) e.pickAddr = 'Ghi rõ số nhà, ngõ, đường để tài xế đón';
    if (dropAddr.trim().length < 5) e.dropAddr = 'Ghi rõ địa chỉ trả';
    if (name.trim().length < 2) e.name = 'Nhập tên người đi';
    if (!/^(0|\+84)\d{9}$/.test(phone.replace(/\s/g, ''))) e.phone = 'Số điện thoại không hợp lệ';
    if (mode === 'shared' && pickSeats && seats.length !== pax) e.seats = `Chọn đủ ${pax} ghế trên sơ đồ (đã chọn ${seats.length})`;
    setErrs(e); setError(null);
    if (Object.keys(e).length) return;
    setBusy(true);
    try {
      const b = await api.book({ tripId: id, pickupAreaId: pickup!, pickupAddress: pickAddr.trim(), dropoffAreaId: dropoff!, dropoffAddress: dropAddr.trim(),
        seats: mode === 'whole' ? trip.seatCount : pax, seatNos: mode === 'shared' && pickSeats ? seats : undefined, wholeCar: mode === 'whole',
        paymentMethod: pay, contactName: name.trim(), contactPhone: phone.replace(/\s/g, ''), note: note.trim() || undefined }, key.current);
      router.replace({ pathname: '/booking/[id]', params: { id: String(b.id), created: '1' } });
    } catch (x) {
      key.current = newIdempotencyKey();
      setError((x as Error).message);
      if (x instanceof ApiError && x.code === 'SEAT_TAKEN') { setSeats([]); reload(); }
    } finally { setBusy(false); }
  };

  return (
    <View style={{ flex: 1 }}>
      <Screen>
        <Card>
          <Row style={{ justifyContent: 'space-between' }}>
            <Text style={{ fontWeight: '800', fontSize: 16, color: C.text, flex: 1 }}>{trip.routeName}</Text>
            <Muted>{dayLabel(isoDate(new Date(trip.departureTime)))}</Muted>
          </Row>
          <Row style={{ marginTop: 10, gap: 14 }}>
            <View>
              <Text style={{ fontSize: 22, fontWeight: '800', color: C.text }}>{hhmm(trip.departureTime)}</Text>
              <Muted>Đón đến {hhmm(trip.pickupUntil)}</Muted>
            </View>
            <View style={{ flex: 1, alignItems: 'center' }}>
              <Muted>{duration(trip.durationMinutes)} · {Math.round(trip.distanceKm)} km</Muted>
              <View style={{ height: 2, alignSelf: 'stretch', backgroundColor: C.border, marginTop: 4 }} />
            </View>
            <View style={{ alignItems: 'flex-end' }}>
              <Text style={{ fontSize: 22, fontWeight: '800', color: C.sub }}>~{hhmm(trip.arriveAt)}</Text>
              <Muted>Dự kiến đến</Muted>
            </View>
          </Row>
          <Divider />
          <Row style={{ gap: 10 }}>
            <Avatar text={initials(trip.driverName)} color={C.driver} />
            <View style={{ flex: 1 }}>
              <Text style={{ fontWeight: '700', color: C.text }}>Tài xế {trip.driverName}</Text>
              <Muted>{trip.vehicleTypeLabel} · {trip.vehicleModel}{trip.vehicleColor ? ` (${trip.vehicleColor})` : ''} · {trip.busPlate}</Muted>
            </View>
          </Row>
          {trip.amenities.length > 0 && (
            <Row style={{ flexWrap: 'wrap', gap: 12, marginTop: 10 }}>
              {trip.amenities.map((a) => <Row key={a} style={{ gap: 4 }}><Icon name={AMENITY_ICON[a] ?? 'checkmark'} size={15} color={C.ok} /><Muted>{amenityLabel(a)}</Muted></Row>)}
            </Row>
          )}
          {trip.note ? <Notice text={`Tài xế ghi chú: ${trip.note}`} /> : null}
        </Card>

        {!bookable && <Notice kind="warn" text="Chuyến đã ngừng nhận khách (tài xế đã bắt đầu đón hoặc chuyến đã hủy)." />}

        <Card>
          <Title>Hình thức đi</Title>
          <Segmented value={mode} onChange={(v) => setMode(v)} options={[
            { value: 'shared', label: `Đi ghép · ${vnd(trip.seatPrice)}/ghế`, icon: 'people-outline' },
            ...(canWhole ? [{ value: 'whole' as Mode, label: `Bao xe · ${vnd(trip.wholeCarPrice)}`, icon: 'car-outline' as const }] : []),
          ]} />
          {mode === 'shared' ? (
            <>
              <Row style={{ justifyContent: 'space-between', marginBottom: 10 }}>
                <View><Text style={{ fontWeight: '700', color: C.text }}>Số người</Text><Muted>Còn {free}/{trip.seatCount} chỗ trống</Muted></View>
                <Stepper value={pax} onChange={setPax} min={1} max={Math.max(1, free)} />
              </Row>
              <Segmented value={pickSeats ? 'pick' : 'auto'} onChange={(v) => setPickSeats(v === 'pick')} options={[
                { value: 'auto', label: 'Tự xếp ghế', icon: 'flash-outline' }, { value: 'pick', label: 'Chọn ghế', icon: 'grid-outline' }]} />
              {pickSeats ? (
                <>
                  <SeatMap seatCount={trip.seatCount} taken={taken} selected={seats} onToggle={toggleSeat} />
                  <Muted style={{ textAlign: 'center', marginTop: 8 }}>Đã chọn {seats.length}/{pax} ghế{seats.length ? `: ${seats.join(', ')}` : ''}</Muted>
                  {errs.seats ? <Text style={{ color: C.danger, textAlign: 'center' }}>{errs.seats}</Text> : null}
                </>
              ) : <Muted>Hệ thống xếp ghế liền nhau còn trống gần cửa nhất.</Muted>}
            </>
          ) : (
            <Notice kind="info" text={`Bao trọn ${trip.vehicleTypeLabel} (${trip.seatCount} chỗ), tài xế không nhận thêm khách khác.`} />
          )}
        </Card>

        <Card>
          <Row style={{ gap: 8, marginBottom: 8 }}><Icon name="ellipse" size={12} color={C.primary} /><Title style={{ marginBottom: 0 }}>Điểm đón</Title></Row>
          <Select label="Khu vực đón" icon="map-outline" value={pickup} onChange={setPickup} error={errs.pickup} title="Tài xế đón ở các khu vực"
            options={trip.pickupAreas.map((a) => ({ value: a.areaId, label: a.areaName, sub: a.description ?? undefined, group: a.province,
              right: a.surcharge ? `+${vnd(a.surcharge)}` : 'Không phụ thu' }))} />
          <Field label="Địa chỉ cụ thể" icon="home-outline" value={pickAddr} onChangeText={setPickAddr} error={errs.pickAddr}
            placeholder="Số nhà, ngõ, đường / tòa nhà, cổng..." autoCapitalize="sentences" />
          <Row style={{ gap: 8, marginBottom: 8, marginTop: 4 }}><Icon name="location" size={14} color={C.accent} /><Title style={{ marginBottom: 0 }}>Điểm trả</Title></Row>
          <Select label="Khu vực trả" icon="map-outline" value={dropoff} onChange={setDropoff} error={errs.dropoff} title="Tài xế trả ở các khu vực"
            options={trip.dropoffAreas.map((a) => ({ value: a.areaId, label: a.areaName, sub: a.description ?? undefined, group: a.province,
              right: a.surcharge ? `+${vnd(a.surcharge)}` : 'Không phụ thu' }))} />
          <Field label="Địa chỉ cụ thể" icon="flag-outline" value={dropAddr} onChangeText={setDropAddr} error={errs.dropAddr}
            placeholder="Số nhà, đường, khách sạn..." autoCapitalize="sentences" />
        </Card>

        <Card>
          <Title>Người đi</Title>
          <Field label="Họ tên" icon="person-outline" value={name} onChangeText={setName} error={errs.name} autoCapitalize="words" />
          <Field label="Số điện thoại" icon="call-outline" value={phone} onChangeText={setPhone} keyboardType="phone-pad" error={errs.phone}
            hint="Tài xế gọi số này trước khi đến đón" />
          <Field label="Ghi chú cho tài xế" icon="chatbox-outline" value={note} onChangeText={setNote} placeholder="Có hành lý lớn, trẻ nhỏ, cần đón đúng giờ..." multiline autoCapitalize="sentences" />
        </Card>

        <Card>
          <Title>Thanh toán</Title>
          {([['CASH', 'cash-outline', 'Tiền mặt khi lên xe', 'Chỗ được giữ ngay, trả tài xế khi đón'],
            ['ONLINE', 'card-outline', 'Thanh toán online', 'Giữ chỗ 10 phút để thanh toán, được hoàn tiền nếu tài xế hủy']] as const).map(([v, icon, t, d]) => (
            <Pressable key={v} onPress={() => setPay(v)} style={{ flexDirection: 'row', gap: 12, alignItems: 'center', padding: 12, borderRadius: R.md,
              borderWidth: 1.5, borderColor: pay === v ? C.primary : C.border, backgroundColor: pay === v ? C.primarySoft : C.card, marginBottom: 8 }}>
              <Icon name={icon} size={22} color={pay === v ? C.primary : C.sub} />
              <View style={{ flex: 1 }}><Text style={{ fontWeight: '700', color: C.text }}>{t}</Text><Muted>{d}</Muted></View>
              <Icon name={pay === v ? 'radio-button-on' : 'radio-button-off'} color={pay === v ? C.primary : C.muted} />
            </Pressable>
          ))}
          <Divider />
          <KV k={mode === 'whole' ? `Bao xe ${trip.seatCount} chỗ` : `${vnd(trip.seatPrice)} × ${pax} ghế`} v={vnd(base)} />
          {pa?.surcharge ? <KV k={`Phụ thu đón ${pa.areaName}`} v={vnd(pa.surcharge)} /> : null}
          {da?.surcharge ? <KV k={`Phụ thu trả ${da.areaName}`} v={vnd(da.surcharge)} /> : null}
          <Muted style={{ marginTop: 4 }}>Ngày lễ, Tết giá có thể cao hơn; tổng tiền chính xác hiển thị sau khi đặt.</Muted>
          <Muted style={{ marginTop: 4 }}>Không thu phí dịch vụ. Hủy miễn phí trước giờ xuất phát 1 tiếng.</Muted>
        </Card>
        <ErrorText error={error} />
      </Screen>
      <BottomBar>
        <View style={{ flex: 1 }}>
          <Muted>{n} chỗ · {pay === 'CASH' ? 'Tiền mặt' : 'Online'}</Muted>
          <Text style={{ fontSize: 20, fontWeight: '800', color: C.accent }}>{vnd(total)}</Text>
        </View>
        <Button title={user ? 'Đặt chỗ' : 'Đăng nhập để đặt'} kind="accent" onPress={submit} loading={busy} disabled={!bookable} style={{ minWidth: 160 }} />
      </BottomBar>
    </View>
  );
}
