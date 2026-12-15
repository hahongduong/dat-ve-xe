import React, { useState } from 'react';
import { Text } from 'react-native';
import { errMsg, Stat, useLoad } from '../../components/admin';
import { C } from '../../components/theme';
import { Button, Card, ErrorText, KV, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { isoDate, vnd } from '../../lib/format';

/** Tong quan QUAN TRI: so lieu toan san, cac nha xe, cong cu van hanh. */
export default function AdminHome() {
  const today = isoDate(new Date());
  const trips = useLoad(() => api.adminTrips(today));
  const rev = useLoad(() => api.revenue(today.slice(0, 8) + '01', today));
  const ops = useLoad(() => api.operators());
  const [matching, setMatching] = useState(false);
  const [note, setNote] = useState<string | null>(null);

  const tickets = rev.data?.operators.reduce((n, o) => n + o.tickets, 0) ?? 0;
  const byOp = (id: number) => rev.data?.operators.find((o) => o.operatorId === id);

  const matchNow = async () => {
    setMatching(true); setNote(null);
    try { await api.matchNow(); setNote('Đã chạy ghép xe cho các yêu cầu đang chờ.'); } catch (e) { setNote(errMsg(e)); } finally { setMatching(false); }
  };

  return (
    <Screen>
      <Row style={{ flexWrap: 'wrap', gap: 10, marginBottom: 16, alignItems: 'stretch' }}>
        <Stat label="Nhà xe trên sàn" value={ops.loading ? '…' : String(ops.data?.length ?? 0)} />
        <Stat label="Chuyến hôm nay (toàn sàn)" value={trips.loading ? '…' : String(trips.data?.filter((t) => t.status !== 'CANCELLED').length ?? 0)} />
        <Stat label="Vé bán tháng này" value={rev.loading ? '…' : String(tickets)} />
        <Stat label="Doanh thu nền tảng (tháng)" color={C.ok} value={rev.loading ? '…' : vnd(rev.data?.totalPlatformRevenue)} />
      </Row>
      <ErrorText error={ops.error ?? trips.error ?? rev.error} />

      <Title>Các nhà xe</Title>
      {ops.data?.map((o) => (
        <Card key={o.id}>
          <Row style={{ justifyContent: 'space-between' }}>
            <Text style={{ fontWeight: '700', color: C.text }}>{o.name}</Text>
            <Muted>#{o.id}</Muted>
          </Row>
          <KV k="Hotline" v={o.hotline ?? '-'} />
          <KV k="Hoa hồng" v={`${Math.round(Number(o.commissionRate) * 100)}%`} />
          <KV k="Vé tháng này" v={byOp(o.id)?.tickets ?? 0} />
          <KV k="Nền tảng thu (tháng)" v={vnd(byOp(o.id)?.platformRevenue ?? 0)} bold />
        </Card>
      ))}

      <Card>
        <Title>Vận hành xe ghép</Title>
        <Muted style={{ marginBottom: 10 }}>Hệ thống tự ghép xe mỗi 15 giây. Bấm để ghép ngay (dùng khi demo).</Muted>
        {note && <Muted style={{ marginBottom: 8 }}>{note}</Muted>}
        <Button title="⚡ Chạy ghép xe ngay" kind="secondary" loading={matching} onPress={matchNow} />
      </Card>
    </Screen>
  );
}
