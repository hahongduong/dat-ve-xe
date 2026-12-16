import { router } from 'expo-router';
import React, { useState } from 'react';
import { Pressable, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { DatePicker } from '../../components/DatePicker';
import { Select } from '../../components/Select';
import { Stepper } from '../../components/Stepper';
import { C, R } from '../../components/theme';
import { TimePicker } from '../../components/TimePicker';
import { Button, Card, ErrorText, Icon, Muted, Row, Screen, type IconName } from '../../components/ui';
import { useAuth } from '../../lib/auth';
import { areaOptions, POPULAR, provinceOptions, useAreas } from '../../lib/data';
import { addDays, isoDate, today } from '../../lib/format';

const PERKS: [IconName, string, string][] = [
  ['home-outline', 'Đón tận nơi', 'Chọn khu vực đón / trả, ghi rõ số nhà, ngõ'],
  ['shield-checkmark-outline', 'Tài xế đã xác minh', 'GPLX đúng hạng xe, xe còn hạn đăng kiểm'],
  ['cash-outline', 'Trả tiền khi lên xe', 'Hoặc thanh toán online giữ chỗ chắc chắn'],
  ['people-outline', 'Đi ghép hoặc bao xe', 'Tự chọn số người, ghế ngồi, không tự ghép'],
];

export default function Home() {
  const insets = useSafeAreaInsets();
  const { user } = useAuth();
  const { data: areas, error } = useAreas();
  const [pickProv, setPickProv] = useState<string | null>('Hà Nội');
  const [pickArea, setPickArea] = useState<number | null>(null);
  const [dropProv, setDropProv] = useState<string | null>(null);
  const [dropArea, setDropArea] = useState<number | null>(null);
  const [date, setDate] = useState(today());
  const [time, setTime] = useState<string | null>(null);
  const [pax, setPax] = useState(1);
  const [err, setErr] = useState<string | null>(null);

  const all = areas ?? [];
  const swap = () => { setPickProv(dropProv); setDropProv(pickProv); setPickArea(dropArea); setDropArea(pickArea); };
  const search = () => {
    if (!pickProv || !dropProv) { setErr('Chọn tỉnh / thành nơi đón và nơi trả'); return; }
    if (pickProv === dropProv && (!pickArea || pickArea === dropArea)) { setErr('Nơi đón và nơi trả đang trùng nhau'); return; }
    setErr(null);
    router.push({ pathname: '/search', params: { pickupProvince: pickProv, dropoffProvince: dropProv, date, passengers: String(pax),
      ...(pickArea ? { pickupAreaId: String(pickArea) } : {}), ...(dropArea ? { dropoffAreaId: String(dropArea) } : {}), ...(time ? { time } : {}) } });
  };

  return (
    <Screen padded={false}>
      <View style={{ backgroundColor: C.primary, paddingTop: insets.top + 18, paddingHorizontal: 20, paddingBottom: 70 }}>
        <Row style={{ justifyContent: 'space-between' }}>
          <View style={{ flex: 1 }}>
            <Text style={{ color: '#cfe0ff', fontWeight: '700', fontSize: 12.5, letterSpacing: 0.8 }}>XE GHÉP · XE TIỆN CHUYẾN MIỀN BẮC</Text>
            <Text style={{ color: '#fff', fontSize: 24, fontWeight: '800', marginTop: 6 }}>{user ? `Chào ${user.fullName.split(' ').pop()},` : 'Xin chào,'} hôm nay bạn đi đâu?</Text>
          </View>
          {!user && (
            <Pressable onPress={() => router.push({ pathname: '/auth/login', params: { portal: 'CUSTOMER' } })}
              style={{ backgroundColor: 'rgba(255,255,255,.16)', paddingHorizontal: 12, paddingVertical: 8, borderRadius: 99 }}>
              <Text style={{ color: '#fff', fontWeight: '700' }}>Đăng nhập</Text>
            </Pressable>
          )}
        </Row>
      </View>

      <View style={{ paddingHorizontal: 16, marginTop: -54 }}>
        <Card style={{ padding: 18 }}>
          <Row style={{ gap: 8, marginBottom: 8 }}>
            <View style={{ width: 22, height: 22, borderRadius: 11, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' }}>
              <View style={{ width: 8, height: 8, borderRadius: 4, backgroundColor: C.primary }} />
            </View>
            <Text style={{ fontWeight: '800', color: C.text, fontSize: 15 }}>Điểm đón</Text>
          </Row>
          <Row style={{ gap: 10, marginBottom: 6 }}>
            <Select compact value={pickProv} placeholder="Tỉnh / thành" title="Đón ở tỉnh / thành nào?" options={provinceOptions(all)}
              onChange={(v) => { setPickProv(v); setPickArea(null); }} />
            <Select compact value={pickArea} placeholder="Mọi khu vực" title={`Khu vực đón${pickProv ? ' · ' + pickProv : ''}`}
              options={areaOptions(all, pickProv)} clearable clearLabel="Mọi khu vực trong tỉnh" onChange={setPickArea} />
          </Row>

          <Row style={{ marginVertical: 4 }}>
            <View style={{ flex: 1, height: 1, backgroundColor: C.line }} />
            <Pressable onPress={swap} style={{ width: 36, height: 36, borderRadius: 18, borderWidth: 1, borderColor: C.border, alignItems: 'center', justifyContent: 'center', backgroundColor: C.card, marginHorizontal: 8 }}>
              <Icon name="swap-vertical" color={C.primary} />
            </Pressable>
            <View style={{ flex: 1, height: 1, backgroundColor: C.line }} />
          </Row>

          <Row style={{ gap: 8, marginBottom: 8 }}>
            <Icon name="location" color={C.accent} size={22} />
            <Text style={{ fontWeight: '800', color: C.text, fontSize: 15 }}>Điểm trả</Text>
          </Row>
          <Row style={{ gap: 10, marginBottom: 16 }}>
            <Select compact value={dropProv} placeholder="Tỉnh / thành" title="Đến tỉnh / thành nào?" options={provinceOptions(all)}
              onChange={(v) => { setDropProv(v); setDropArea(null); }} />
            <Select compact value={dropArea} placeholder="Mọi khu vực" title={`Khu vực trả${dropProv ? ' · ' + dropProv : ''}`}
              options={areaOptions(all, dropProv)} clearable clearLabel="Mọi khu vực trong tỉnh" onChange={setDropArea} />
          </Row>

          <Row style={{ gap: 10, marginBottom: 14 }}>
            <DatePicker compact label="Ngày đi" value={date} onChange={setDate} min={today()} max={isoDate(addDays(new Date(), 30))} />
            <TimePicker compact label="Giờ muốn đi" value={time} onChange={setTime} anyLabel="Giờ bất kỳ" step={15} />
          </Row>

          <Row style={{ justifyContent: 'space-between', marginBottom: 16, paddingVertical: 4 }}>
            <Row style={{ gap: 8 }}><Icon name="people-outline" color={C.primary} /><Text style={{ fontWeight: '700', color: C.text }}>Số người đi</Text></Row>
            <Stepper value={pax} onChange={setPax} min={1} max={15} />
          </Row>
          <ErrorText error={err ?? error} />
          <Button title="Tìm chuyến xe" icon="search" kind="accent" onPress={search} />
        </Card>

        <Text style={{ fontWeight: '800', fontSize: 15, color: C.text, marginTop: 8, marginBottom: 10 }}>Tuyến phổ biến</Text>
        <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 8, marginBottom: 18 }}>
          {POPULAR.map(([a, b]) => (
            <Pressable key={a + b} onPress={() => { setPickProv(a); setDropProv(b); setPickArea(null); setDropArea(null); }}
              style={{ flexDirection: 'row', alignItems: 'center', gap: 6, backgroundColor: C.card, borderWidth: 1, borderColor: C.border, borderRadius: 99, paddingHorizontal: 12, paddingVertical: 8 }}>
              <Text style={{ color: C.text, fontWeight: '600', fontSize: 13 }}>{a}</Text>
              <Icon name="arrow-forward" size={13} color={C.muted} />
              <Text style={{ color: C.text, fontWeight: '600', fontSize: 13 }}>{b}</Text>
            </Pressable>
          ))}
        </View>

        <Card onPress={() => router.push('/requests')} style={{ backgroundColor: C.accentSoft, borderColor: '#fcd9c2', flexDirection: 'row', alignItems: 'center', gap: 12 }}>
          <View style={{ width: 44, height: 44, borderRadius: R.md, backgroundColor: C.accent, alignItems: 'center', justifyContent: 'center' }}>
            <Icon name="navigate" color="#fff" size={22} />
          </View>
          <View style={{ flex: 1 }}>
            <Text style={{ fontWeight: '800', color: C.text }}>Không có giờ phù hợp?</Text>
            <Muted>Đăng yêu cầu chuyến riêng, tài xế gần bạn sẽ nhận và gọi lại.</Muted>
          </View>
          <Icon name="chevron-forward" color={C.accent} />
        </Card>

        <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 10, marginTop: 4 }}>
          {PERKS.map(([icon, t, d]) => (
            <View key={t} style={{ flexBasis: '47%', flexGrow: 1, backgroundColor: C.card, borderRadius: R.md, padding: 14, borderWidth: 1, borderColor: C.border }}>
              <Icon name={icon} color={C.primary} size={22} />
              <Text style={{ fontWeight: '700', color: C.text, marginTop: 8 }}>{t}</Text>
              <Muted style={{ marginTop: 2 }}>{d}</Muted>
            </View>
          ))}
        </View>
      </View>
    </Screen>
  );
}
