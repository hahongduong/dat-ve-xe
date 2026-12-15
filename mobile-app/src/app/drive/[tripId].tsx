import { router, useLocalSearchParams } from 'expo-router';
import React, { useState } from 'react';
import { Text } from 'react-native';
import { errMsg, TRIP_STATUS, useLoad } from '../../components/admin';
import { C } from '../../components/theme';
import { Badge, Button, Card, Empty, ErrorText, Field, KV, Loading, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { ddmm, hhmm } from '../../lib/format';
import type { Passenger } from '../../lib/types';
import { useLocationShare } from '../../lib/useLocationShare';

/** Man hinh tai xe chay 1 chuyen: chia se GPS, soat ve, danh sach khach theo diem don. */
export default function DriveTrip() {
  const tripId = Number(useLocalSearchParams<{ tripId: string }>().tripId);
  const trip = useLoad(() => api.trip(tripId), [tripId]);
  const pax = useLoad(() => api.passengers(tripId), [tripId]);
  const gps = useLocationShare(tripId, trip.data?.busPlate);
  const [code, setCode] = useState('');
  const [checking, setChecking] = useState(false);
  const [result, setResult] = useState<{ ok: boolean; text: string } | null>(null);
  const [sim, setSim] = useState(false);

  const stopName = (order: number) => trip.data?.stops.find((s) => s.order === order)?.name ?? `Điểm ${order + 1}`;
  const checkIn = async () => {
    if (!code.trim()) return;
    setChecking(true); setResult(null);
    try {
      const p = await api.checkIn(tripId, code);
      setResult({ ok: true, text: `✓ Hợp lệ: ghế ${p.seatNos.join(', ')}, xuống tại ${stopName(p.toStop)}` });
      setCode(''); pax.reload();
    } catch (e) { setResult({ ok: false, text: '✗ ' + errMsg(e) }); } finally { setChecking(false); }
  };
  const toggleSim = async () => {
    try { if (sim) await api.stopSim(tripId); else await api.startSim(tripId); setSim(!sim); }
    catch (e) { setResult({ ok: false, text: errMsg(e) }); }
  };

  if (trip.loading && !trip.data) return <Loading />;
  const t = trip.data;
  const list = pax.data ?? [];
  const boarded = list.filter((p) => p.boardedAt).length;
  const seatsTotal = (ps: Passenger[]) => ps.reduce((n, p) => n + p.seatNos.length, 0);
  const byStop = list.reduce<Record<number, Passenger[]>>((m, p) => { (m[p.fromStop] ??= []).push(p); return m; }, {});
  const st = t ? TRIP_STATUS[t.status] ?? { label: t.status, color: C.muted } : null;

  return (
    <Screen>
      <ErrorText error={trip.error} />
      {t && st && (
        <Card>
          <Row style={{ justifyContent: 'space-between' }}>
            <Title>{t.routeName}</Title>
            <Badge label={st.label} color={st.color} />
          </Row>
          <KV k="Xuất bến" v={`${hhmm(t.departureTime)} · ${ddmm(t.departureTime)}`} />
          <KV k="Xe" v={`${t.busPlate} · ${t.seatCount} ghế`} />
          <KV k="Khách đã lên" v={`${boarded} / ${list.length} vé (${seatsTotal(list)} ghế)`} bold />
        </Card>
      )}

      <Card>
        <Title>Vị trí xe</Title>
        <Muted style={{ marginBottom: 10 }}>
          {gps.sharing
            ? `Đang gửi vị trí cho khách theo dõi${gps.lastSent ? ` · lần cuối ${hhmm(gps.lastSent.toISOString())}` : ''}. Giữ màn hình này mở khi chạy.`
            : 'Bật khi bắt đầu chạy để khách thấy xe trên bản đồ và giờ đến dự kiến.'}
        </Muted>
        <ErrorText error={gps.error} />
        <Button title={gps.sharing ? 'Dừng chia sẻ vị trí' : '📍 Bắt đầu chia sẻ vị trí'} kind={gps.sharing ? 'danger' : 'primary'}
          onPress={gps.sharing ? gps.stop : gps.start} disabled={!t} style={{ backgroundColor: gps.sharing ? C.danger : C.driver, borderColor: gps.sharing ? C.danger : C.driver }} />
        <Row style={{ gap: 8, marginTop: 8 }}>
          <Button title="Xem bản đồ" kind="secondary" style={{ flex: 1, paddingVertical: 9 }} onPress={() => router.push(`/track/${tripId}`)} />
          <Button title={sim ? 'Dừng giả lập' : 'Giả lập xe chạy (demo)'} kind="secondary" style={{ flex: 1, paddingVertical: 9 }} onPress={toggleSim} />
        </Row>
      </Card>

      <Card>
        <Title>Soát vé</Title>
        <Field label="Mã vé trên vé QR của khách" value={code} onChangeText={(v) => setCode(v.toUpperCase())}
          placeholder="DVX-XXXXXXXX" autoCapitalize="characters" onSubmitEditing={checkIn} returnKeyType="done" />
        {result && <Text style={{ color: result.ok ? C.ok : C.danger, fontWeight: '600', marginBottom: 8 }}>{result.text}</Text>}
        <Button title="Soát vé" onPress={checkIn} loading={checking} disabled={!code.trim()}
          style={{ backgroundColor: C.driver, borderColor: C.driver }} />
      </Card>

      <Title>Khách theo điểm đón</Title>
      <ErrorText error={pax.error} />
      {pax.loading && !pax.data ? <Loading /> : list.length === 0 ? <Empty text="Chưa có vé nào được bán cho chuyến này." /> : null}
      {Object.keys(byStop).map(Number).sort((a, b) => a - b).map((from) => (
        <Card key={from}>
          <Row style={{ justifyContent: 'space-between', marginBottom: 4 }}>
            <Text style={{ fontWeight: '700', color: C.text, flex: 1 }}>Đón tại {stopName(from)}</Text>
            <Muted>{seatsTotal(byStop[from])} ghế</Muted>
          </Row>
          {byStop[from].map((p) => (
            <Row key={p.bookingId} style={{ justifyContent: 'space-between', paddingVertical: 5, borderTopWidth: 1, borderTopColor: C.border }}>
              <Text style={{ color: C.text, flex: 1 }}>
                Ghế <Text style={{ fontWeight: '700' }}>{p.seatNos.join(', ')}</Text>
                <Text style={{ color: C.muted }}> → {stopName(p.toStop)} · {p.ticketCode}</Text>
              </Text>
              {p.boardedAt ? <Badge label={`Đã lên ${hhmm(p.boardedAt)}`} color={C.ok} /> : <Badge label="Chưa lên" color={C.muted} />}
            </Row>
          ))}
        </Card>
      ))}
    </Screen>
  );
}
