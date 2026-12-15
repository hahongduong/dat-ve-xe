import React, { useState } from 'react';
import { Text } from 'react-native';
import { Chips, Stat, useLoad } from '../../components/admin';
import { C } from '../../components/theme';
import { Card, Empty, ErrorText, KV, Loading, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { isoDate, vnd } from '../../lib/format';

type Range = 'today' | '7d' | 'month' | 'lastMonth';
function rangeOf(r: Range): [string, string] {
  const now = new Date();
  if (r === 'today') return [isoDate(now), isoDate(now)];
  if (r === '7d') { const a = new Date(now); a.setDate(a.getDate() - 6); return [isoDate(a), isoDate(now)]; }
  if (r === 'month') return [isoDate(new Date(now.getFullYear(), now.getMonth(), 1)), isoDate(now)];
  return [isoDate(new Date(now.getFullYear(), now.getMonth() - 1, 1)), isoDate(new Date(now.getFullYear(), now.getMonth(), 0))];
}

export default function Revenue() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const [range, setRange] = useState<Range>('month');
  const [from, to] = rangeOf(range);
  const ops = useLoad(() => api.operators());
  const { data, error, loading } = useLoad(() => api.revenue(from, to), [from, to]);
  const opName = (id: number) => ops.data?.find((o) => o.id === id)?.name ?? `Nhà xe #${id}`;

  const sum = (k: 'tickets' | 'ticketRevenue' | 'serviceFees' | 'commission') =>
    data?.operators.reduce((n, o) => n + Number(o[k]), 0) ?? 0;

  return (
    <Screen>
      <Chips value={range} onChange={setRange} options={[
        { value: 'today', label: 'Hôm nay' }, { value: '7d', label: '7 ngày' },
        { value: 'month', label: 'Tháng này' }, { value: 'lastMonth', label: 'Tháng trước' }]} />
      <Muted style={{ marginBottom: 10 }}>Từ {from} đến {to} (vé đã xuất, theo ngày đặt)</Muted>
      <ErrorText error={error} />
      {loading && !data ? <Loading /> : null}
      {data && (
        <>
          <Row style={{ flexWrap: 'wrap', gap: 10, marginBottom: 16, alignItems: 'stretch' }}>
            <Stat label="Vé đã bán" value={String(sum('tickets'))} />
            <Stat label="Tiền vé" value={vnd(sum('ticketRevenue'))} />
            <Stat label="Tiền trả nhà xe" value={vnd(data.totalOperatorPayout)} color={C.primary} />
            {isAdmin && <Stat label="Doanh thu nền tảng" value={vnd(data.totalPlatformRevenue)} color={C.ok} />}
          </Row>
          <Title>{isAdmin ? 'Theo nhà xe' : 'Chi tiết'}</Title>
          {data.operators.length === 0 && <Empty text="Chưa có vé nào trong khoảng này." />}
          {data.operators.map((o) => (
            <Card key={o.operatorId}>
              <Text style={{ fontWeight: '700', color: C.text, marginBottom: 4 }}>{opName(o.operatorId)}</Text>
              <KV k="Số vé" v={o.tickets} />
              <KV k="Tiền vé" v={vnd(o.ticketRevenue)} />
              <KV k="Hoa hồng nền tảng" v={'− ' + vnd(o.commission)} />
              <KV k="Tiền trả nhà xe" v={vnd(o.operatorPayout)} bold />
              {isAdmin && (
                <>
                  <KV k="Phí dịch vụ thu từ khách" v={vnd(o.serviceFees)} />
                  <KV k="Phí giữ lại khi khách hủy" v={vnd(o.retainedFeesFromCancellations)} />
                  <KV k="Nền tảng thu" v={vnd(o.platformRevenue)} bold />
                </>
              )}
            </Card>
          ))}
        </>
      )}
    </Screen>
  );
}
