import { router, useFocusEffect } from 'expo-router';
import React, { useCallback, useEffect, useState } from 'react';
import { Text, View } from 'react-native';
import { DatePicker } from '../../components/DatePicker';
import { Select } from '../../components/Select';
import { Stepper } from '../../components/Stepper';
import { C } from '../../components/theme';
import { TimePicker } from '../../components/TimePicker';
import { Badge, Button, Card, ErrorText, Field, Icon, KV, Muted, Notice, Row, Screen, Segmented, Title } from '../../components/ui';
import { api, ApiError } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { areaOptions, useAreas, useLoad } from '../../lib/data';
import { addDays, dayLabel, duration, hhmm, isoDate, REQUEST_STATUS, toInstant, today, vnd } from '../../lib/format';
import type { Estimate } from '../../lib/types';

/**
 * DAT XE THEO YEU CAU: khach dang chuyen (gio, diem don / tra, so nguoi, gia de xuat).
 * Khong ghep tu dong: tai xe xem danh sach va tu bam nhan; khach thay ten, xe, SDT tai xe khi duoc nhan.
 */
export default function Requests() {
  const { user } = useAuth();
  const areas = useAreas().data ?? [];
  const [pickup, setPickup] = useState<number | null>(null);
  const [dropoff, setDropoff] = useState<number | null>(null);
  const [pickAddr, setPickAddr] = useState('');
  const [dropAddr, setDropAddr] = useState('');
  const [date, setDate] = useState(today());
  const [time, setTime] = useState<string | null>(null);
  const [pax, setPax] = useState(1);
  const [privateCar, setPrivateCar] = useState(false);
  const [price, setPrice] = useState('');
  const [note, setNote] = useState('');
  const [name, setName] = useState(user?.fullName ?? '');
  const [phone, setPhone] = useState(user?.phone ?? '');
  const [est, setEst] = useState<Estimate | null>(null);
  const [errs, setErrs] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const mine = useLoad(async () => (user ? api.myRequests() : []), [user?.id]);
  useFocusEffect(useCallback(() => { mine.reload(); }, [mine.reload]));
  useEffect(() => { if (user) { setName((n) => n || user.fullName); setPhone((p) => p || (user.phone ?? '')); } }, [user]);

  useEffect(() => {
    if (!pickup || !dropoff || pickup === dropoff) { setEst(null); return; }
    api.estimate({ pickupAreaId: pickup, dropoffAreaId: dropoff, passengers: pax, privateCar, date })
      .then((e) => { setEst(e); setPrice(String(e.suggestedPrice)); }).catch(() => setEst(null));
  }, [pickup, dropoff, pax, privateCar, date]);

  const submit = async () => {
    if (!user) { router.push({ pathname: '/auth/login', params: { portal: 'CUSTOMER', next: '/requests' } }); return; }
    const e: Record<string, string> = {};
    if (!pickup) e.pickup = 'Chọn khu vực đón';
    if (!dropoff) e.dropoff = 'Chọn khu vực trả';
    if (pickup && pickup === dropoff) e.dropoff = 'Điểm trả trùng điểm đón';
    if (pickAddr.trim().length < 5) e.pickAddr = 'Ghi rõ địa chỉ đón';
    if (dropAddr.trim().length < 5) e.dropAddr = 'Ghi rõ địa chỉ trả';
    if (!time) e.time = 'Chọn giờ đón';
    const p = Number(price.replace(/\D/g, ''));
    if (est && p < est.minPrice) e.price = `Tối thiểu ${vnd(est.minPrice)}`;
    if (!/^(0|\+84)\d{9}$/.test(phone.replace(/\s/g, ''))) e.phone = 'Số điện thoại không hợp lệ';
    if (time && new Date(toInstant(date, time)).getTime() < Date.now() + 30 * 60000) e.time = 'Giờ đón phải sau hiện tại ít nhất 30 phút';
    setErrs(e); setError(null);
    if (Object.keys(e).length) return;
    setBusy(true);
    try {
      const r = await api.createRequest({ pickupAreaId: pickup!, pickupAddress: pickAddr.trim(), dropoffAreaId: dropoff!, dropoffAddress: dropAddr.trim(),
        departureTime: toInstant(date, time!), passengers: pax, privateCar, price: p, note: note.trim() || undefined,
        contactName: name.trim(), contactPhone: phone.replace(/\s/g, '') });
      router.push({ pathname: '/request/[id]', params: { id: String(r.id) } });
      setPickAddr(''); setDropAddr(''); setNote('');
    } catch (x) { setError((x as Error).message); if (x instanceof ApiError) setErrs(x.fields); } finally { setBusy(false); }
  };

  const active = (mine.data ?? []).filter((r) => ['OPEN', 'ACCEPTED', 'PICKED_UP'].includes(r.status));
  return (
    <Screen>
      {active.map((r) => (
        <Card key={r.id} onPress={() => router.push({ pathname: '/request/[id]', params: { id: String(r.id) } })} style={{ borderColor: REQUEST_STATUS[r.status].color }}>
          <Row style={{ justifyContent: 'space-between' }}>
            <Badge label={REQUEST_STATUS[r.status].label} color={REQUEST_STATUS[r.status].color} />
            <Muted>{hhmm(r.departureTime)} · {dayLabel(isoDate(new Date(r.departureTime)))}</Muted>
          </Row>
          <Text style={{ fontWeight: '700', color: C.text, marginTop: 6 }}>{r.pickupArea.name} → {r.dropoffArea.name}</Text>
          {r.driver && <Muted>Tài xế {r.driver.fullName} · {r.driver.plate}</Muted>}
        </Card>
      ))}
      <Notice text="Đặt chuyến riêng theo giờ của bạn. Tài xế xem yêu cầu và tự nhận; bạn thấy tên, biển số và số điện thoại tài xế ngay khi có người nhận." />
      <Card>
        <Title>Hình thức</Title>
        <Segmented value={privateCar ? 'private' : 'shared'} onChange={(v) => setPrivateCar(v === 'private')} options={[
          { value: 'shared', label: 'Đi ghép (rẻ hơn)', icon: 'people-outline' }, { value: 'private', label: 'Bao xe riêng', icon: 'car-outline' }]} />
        <Select label="Đón tại" icon="ellipse-outline" value={pickup} onChange={setPickup} options={areaOptions(areas)} title="Khu vực đón" error={errs.pickup} />
        <Field icon="home-outline" value={pickAddr} onChangeText={setPickAddr} placeholder="Số nhà, ngõ, đường..." error={errs.pickAddr} autoCapitalize="sentences" />
        <Select label="Trả tại" icon="location-outline" value={dropoff} onChange={setDropoff} options={areaOptions(areas)} title="Khu vực trả" error={errs.dropoff} />
        <Field icon="flag-outline" value={dropAddr} onChangeText={setDropAddr} placeholder="Địa chỉ trả cụ thể" error={errs.dropAddr} autoCapitalize="sentences" />
        <Row style={{ gap: 10, marginBottom: 12 }}>
          <DatePicker compact label="Ngày đón" value={date} onChange={setDate} min={today()} max={isoDate(addDays(new Date(), 7))} />
          <TimePicker compact label="Giờ đón" value={time} onChange={setTime} step={15} />
        </Row>
        {errs.time ? <Text style={{ color: C.danger, marginTop: -6, marginBottom: 8, fontSize: 12.5 }}>{errs.time}</Text> : null}
        <Row style={{ justifyContent: 'space-between', marginBottom: 12 }}>
          <Text style={{ fontWeight: '700', color: C.text }}>Số người</Text>
          <Stepper value={pax} onChange={setPax} min={1} max={15} />
        </Row>
        {est && (
          <View style={{ backgroundColor: C.primarySoft, borderRadius: 12, padding: 12, marginBottom: 12 }}>
            <KV k="Quãng đường ước tính" v={`${Math.round(est.distanceKm)} km · ~${duration(est.durationMinutes)}`} />
            <KV k={privateCar ? 'Giá gợi ý cả xe' : `Giá gợi ý (${pax} người)`} v={vnd(est.suggestedPrice)} bold color={C.primary} />
            <Muted>Giá thị trường tham khảo; trả giá thấp quá ít tài xế nhận.</Muted>
          </View>
        )}
        <Field label="Giá bạn trả (đ)" icon="cash-outline" value={price ? Number(price).toLocaleString('vi-VN') : ''} keyboardType="number-pad"
          onChangeText={(v) => setPrice(v.replace(/\D/g, ''))} error={errs.price} hint={est ? `Tối thiểu ${vnd(est.minPrice)}` : 'Chọn điểm đón / trả để xem giá gợi ý'} />
        <Row style={{ gap: 10 }}>
          <View style={{ flex: 1 }}><Field label="Tên người đi" value={name} onChangeText={setName} autoCapitalize="words" /></View>
          <View style={{ flex: 1 }}><Field label="Số điện thoại" value={phone} onChangeText={setPhone} keyboardType="phone-pad" error={errs.phone} /></View>
        </Row>
        <Field label="Ghi chú" value={note} onChangeText={setNote} placeholder="Hành lý, trẻ em, cần xe 7 chỗ..." multiline autoCapitalize="sentences" />
        <ErrorText error={error} />
        <Button title={user ? 'Đăng yêu cầu' : 'Đăng nhập để đăng yêu cầu'} kind="accent" icon="paper-plane" onPress={submit} loading={busy} />
        <Row style={{ gap: 6, marginTop: 10 }}>
          <Icon name="shield-outline" size={15} color={C.muted} />
          <Muted style={{ flex: 1 }}>Mỗi tài khoản tối đa 2 yêu cầu đang chờ. Hủy sau khi tài xế đã nhận nhiều lần sẽ bị tạm khóa.</Muted>
        </Row>
      </Card>
    </Screen>
  );
}
