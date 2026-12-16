import React, { useState } from 'react';
import { RefreshControl, Text, View } from 'react-native';
import { api } from '../lib/api';
import { useLoad } from '../lib/data';
import { downloadFile } from '../lib/download';
import { addDays, ddmm, isoDate, parseDate, today, vnd, vndShort } from '../lib/format';
import { DatePicker } from './DatePicker';
import { C } from './theme';
import { Button, Card, Chip, ErrorText, KV, Muted, Notice, Row, Screen, Stat, Title } from './ui';

type Preset = 'week' | 'month' | 'last' | 'custom';
const range = (p: Preset): [string, string] => {
  const t = parseDate(today());
  if (p === 'week') { const mon = addDays(t, -((t.getDay() + 6) % 7)); return [isoDate(mon), isoDate(addDays(mon, 6))]; }
  if (p === 'month') return [isoDate(new Date(t.getFullYear(), t.getMonth(), 1)), isoDate(new Date(t.getFullYear(), t.getMonth() + 1, 0))];
  return [isoDate(new Date(t.getFullYear(), t.getMonth() - 1, 1)), isoDate(new Date(t.getFullYear(), t.getMonth(), 0))];
};

/** Tuan / thang tinh ca nhung ngay sap toi (ve da dat cho chuyen sap chay). Bao cao thu nhap (tai xe) / doanh thu san (quan tri) + xuat file Excel. */
export function RevenueView({ admin, color = C.primary, extraExports = [] }: {
  admin?: boolean; color?: string; extraExports?: { label: string; path: (from: string, to: string) => string; file: string }[];
}) {
  const [preset, setPreset] = useState<Preset>('month');
  const [[from, to], setRange] = useState(range('month'));
  const [err, setErr] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const { data, error, loading, reload } = useLoad(() => api.revenue(from, to), [from, to]);
  const pick = (p: Preset) => { setPreset(p); if (p !== 'custom') setRange(range(p)); };
  const dl = async (label: string, path: string, file: string) => {
    setBusy(label); setErr(null);
    try { await downloadFile(path, file); } catch (e) { setErr((e as Error).message); } finally { setBusy(null); }
  };
  const passengers = (data?.days ?? []).reduce((s, d) => s + d.passengers, 0);
  const max = Math.max(1, ...(data?.days ?? []).map((d) => d.gross));
  const me = data?.drivers[0];
  const exportsList = [{ label: admin ? 'Doanh thu & đối soát' : 'Thu nhập & chi tiết vé', path: (f: string, t: string) => `/api/bookings/reports/revenue/export?from=${f}&to=${t}`, file: 'doanh-thu' }, ...extraExports];

  return (
    <Screen refreshControl={<RefreshControl refreshing={loading} onRefresh={reload} />}>
      <Row style={{ gap: 8, flexWrap: 'wrap', marginBottom: 12 }}>
        <Chip label="Tuần này" active={preset === 'week'} onPress={() => pick('week')} />
        <Chip label="Tháng này" active={preset === 'month'} onPress={() => pick('month')} />
        <Chip label="Tháng trước" active={preset === 'last'} onPress={() => pick('last')} />
        <Chip label="Tùy chọn" icon="calendar-outline" active={preset === 'custom'} onPress={() => pick('custom')} />
      </Row>
      {preset === 'custom' && (
        <Row style={{ gap: 10, marginBottom: 12 }}>
          <DatePicker compact label="Từ ngày" value={from} onChange={(d) => setRange([d, to < d ? d : to])} min="2024-01-01" max={today()} />
          <DatePicker compact label="Đến ngày" value={to} onChange={(d) => setRange([from, d])} min={from} max={isoDate(addDays(new Date(), 30))} />
        </Row>
      )}
      <ErrorText error={error} />
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 10, marginBottom: 12 }}>
        <Stat label={admin ? 'Tổng tiền xe' : 'Tiền xe'} value={vnd(data?.totalGross)} icon="cash-outline" color={color} />
        <Stat label={admin ? 'Phí sàn (2%)' : 'Thực nhận'} value={vnd(admin ? data?.totalCommission : data?.totalDriverNet)} icon="wallet-outline" color={C.ok} />
        <Stat label="Số khách" value={String(passengers)} icon="people-outline" color={C.accent} />
      </View>

      {!admin && me && (
        <Card>
          <Title>Đối soát với sàn</Title>
          <KV k="Khách trả tiền mặt (bạn đã cầm)" v={vnd(me.cash)} />
          <KV k="Khách trả online (sàn thu hộ)" v={vnd(me.online)} />
          <KV k="Phí sàn (2%)" v={`-${vnd(me.commission)}`} />
          <KV k="Khách không đến" v={`${me.noShows} vé`} />
          <KV k={me.settlement >= 0 ? 'Sàn trả bạn' : 'Bạn nộp lại sàn'} v={vnd(Math.abs(me.settlement))} bold color={me.settlement >= 0 ? C.ok : C.danger} />
        </Card>
      )}

      {(data?.days.length ?? 0) > 0 && (
        <Card>
          <Title>Theo ngày chạy</Title>
          {data!.days.map((d) => (
            <Row key={d.date} style={{ gap: 10, paddingVertical: 5 }}>
              <Text style={{ width: 44, color: C.sub, fontWeight: '600' }}>{ddmm(d.date)}</Text>
              <View style={{ flex: 1, height: 10, backgroundColor: C.line, borderRadius: 5, overflow: 'hidden' }}>
                <View style={{ width: `${(d.gross / max) * 100}%`, height: '100%', backgroundColor: color, borderRadius: 5 }} />
              </View>
              <Text style={{ width: 64, textAlign: 'right', color: C.text, fontWeight: '700' }}>{vndShort(d.gross)}</Text>
              <Muted style={{ width: 52, textAlign: 'right' }}>{d.passengers} khách</Muted>
            </Row>
          ))}
        </Card>
      )}

      {admin && (data?.drivers.length ?? 0) > 0 && (
        <Card>
          <Title>Theo tài xế</Title>
          {data!.drivers.map((d) => (
            <Row key={d.driverId} style={{ justifyContent: 'space-between', paddingVertical: 6, borderBottomWidth: 1, borderColor: C.line }}>
              <View><Text style={{ fontWeight: '700', color: C.text }}>Tài xế #{d.driverId}</Text><Muted>{d.bookings} vé · {d.passengers} khách · {d.noShows} không đến</Muted></View>
              <View style={{ alignItems: 'flex-end' }}><Text style={{ fontWeight: '800', color: C.text }}>{vnd(d.gross)}</Text><Muted>Phí sàn {vnd(d.commission)}</Muted></View>
            </Row>
          ))}
        </Card>
      )}
      {data && data.days.length === 0 && <Notice text="Chưa có vé nào trong khoảng thời gian này." />}

      <Card>
        <Title>Xuất file thống kê (Excel)</Title>
        <Muted style={{ marginBottom: 10 }}>Từ {ddmm(from)} đến {ddmm(to)} · mở bằng Excel / Google Sheets</Muted>
        {exportsList.map((e) => (
          <Button key={e.label} title={e.label} icon="download-outline" kind="secondary" loading={busy === e.label} style={{ marginBottom: 8, borderColor: color }}
            onPress={() => dl(e.label, e.path(from, to), `${e.file}-${from}_${to}.xlsx`)} />
        ))}
        <ErrorText error={err} />
      </Card>
    </Screen>
  );
}
