import { useLocalSearchParams } from 'expo-router';
import React, { useEffect, useState } from 'react';
import { Linking, Text, View } from 'react-native';
import { C } from '../../components/theme';
import { Avatar, Badge, Button, Card, Divider, ErrorText, Icon, KV, Loading, Muted, Notice, Row, Screen } from '../../components/ui';
import { api } from '../../lib/api';
import { useLoad } from '../../lib/data';
import { CANCEL_REASON, dateTime, dayLabel, hhmm, initials, isoDate, REQUEST_STATUS, vnd } from '../../lib/format';

const STEPS = [['OPEN', 'Chờ tài xế nhận'], ['ACCEPTED', 'Tài xế đã nhận'], ['PICKED_UP', 'Đã đón'], ['COMPLETED', 'Hoàn thành']] as const;

export default function RequestDetail() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { data: r, error, reload } = useLoad(() => api.request(Number(id)), [id]);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  useEffect(() => {
    if (!r || !['OPEN', 'ACCEPTED', 'PICKED_UP'].includes(r.status)) return;
    const t = setInterval(reload, 8000); return () => clearInterval(t);
  }, [r?.status]);
  if (!r) return error ? <Screen><ErrorText error={error} /></Screen> : <Loading />;
  const idx = STEPS.findIndex(([s]) => s === r.status);
  const cancel = async () => {
    setBusy(true); setErr(null);
    try { await api.cancelRequest(r.id); reload(); } catch (e) { setErr((e as Error).message); } finally { setBusy(false); }
  };
  return (
    <Screen>
      <Card>
        <Badge label={REQUEST_STATUS[r.status].label} color={REQUEST_STATUS[r.status].color} />
        {idx >= 0 && (
          <Row style={{ marginTop: 14 }}>
            {STEPS.map(([s, l], i) => (
              <View key={s} style={{ flex: 1, alignItems: 'center' }}>
                <View style={{ width: 26, height: 26, borderRadius: 13, alignItems: 'center', justifyContent: 'center', backgroundColor: i <= idx ? C.ok : C.line }}>
                  <Icon name={i <= idx ? 'checkmark' : 'ellipse-outline'} size={14} color={i <= idx ? '#fff' : C.muted} />
                </View>
                <Text style={{ fontSize: 11.5, color: i <= idx ? C.text : C.muted, marginTop: 4, textAlign: 'center' }}>{l}</Text>
              </View>
            ))}
          </Row>
        )}
        {r.status === 'OPEN' && <Notice text="Yêu cầu đang hiển thị cho tài xế quanh khu vực. Bạn sẽ thấy thông tin tài xế ngay khi có người nhận." />}
        {['CANCELLED', 'EXPIRED'].includes(r.status) && <Muted style={{ marginTop: 8 }}>{CANCEL_REASON[r.cancelReason ?? ''] ?? (r.status === 'EXPIRED' ? 'Quá giờ đón mà chưa có tài xế nhận' : '')}</Muted>}
      </Card>
      {r.driver && (
        <Card>
          <Row style={{ gap: 12 }}>
            <Avatar text={initials(r.driver.fullName)} color={C.driver} size={46} />
            <View style={{ flex: 1 }}>
              <Text style={{ fontWeight: '800', color: C.text, fontSize: 16 }}>{r.driver.fullName}</Text>
              <Muted>{r.driver.vehicleType} · {r.driver.vehicleModel}{r.driver.vehicleColor ? ` · ${r.driver.vehicleColor}` : ''}</Muted>
              <Text style={{ fontWeight: '800', color: C.text, marginTop: 2, letterSpacing: 1 }}>{r.driver.plate}</Text>
            </View>
            <Button small icon="call" title="Gọi" kind="secondary" onPress={() => Linking.openURL(`tel:${r.driver!.phone}`)} />
          </Row>
          {r.acceptedAt && <Muted style={{ marginTop: 8 }}>Nhận lúc {dateTime(r.acceptedAt)}</Muted>}
        </Card>
      )}
      <Card>
        <KV k="Giờ đón" v={`${hhmm(r.departureTime)} · ${dayLabel(isoDate(new Date(r.departureTime)))}`} />
        <Divider />
        <Row style={{ gap: 10, alignItems: 'flex-start' }}>
          <Icon name="ellipse" size={12} color={C.primary} style={{ marginTop: 4 }} />
          <View style={{ flex: 1 }}><Text style={{ fontWeight: '700', color: C.text }}>{r.pickupArea.name} · {r.pickupArea.province}</Text><Muted>{r.pickupAddress}</Muted></View>
        </Row>
        <Row style={{ gap: 10, alignItems: 'flex-start', marginTop: 10 }}>
          <Icon name="location" size={14} color={C.accent} style={{ marginTop: 3 }} />
          <View style={{ flex: 1 }}><Text style={{ fontWeight: '700', color: C.text }}>{r.dropoffArea.name} · {r.dropoffArea.province}</Text><Muted>{r.dropoffAddress}</Muted></View>
        </Row>
        <Divider />
        <KV k="Hình thức" v={r.privateCar ? 'Bao xe riêng' : 'Đi ghép'} />
        <KV k="Số người" v={r.passengers} />
        <KV k="Quãng đường" v={`~${Math.round(r.distanceKm)} km`} />
        {r.note ? <KV k="Ghi chú" v={r.note} /> : null}
        <KV k="Giá (trả tài xế)" v={vnd(r.price)} bold color={C.accent} />
      </Card>
      <ErrorText error={err} />
      {['OPEN', 'ACCEPTED'].includes(r.status) && (
        <Button title="Hủy yêu cầu" kind="ghost" icon="close-circle-outline" onPress={cancel} loading={busy} />
      )}
      {r.status === 'ACCEPTED' && <Muted style={{ textAlign: 'center', marginTop: 6 }}>Hủy sau khi tài xế đã nhận sẽ bị tính vào số lần hủy của bạn.</Muted>}
    </Screen>
  );
}
