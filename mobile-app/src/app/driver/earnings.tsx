import React from 'react';
import { RevenueView } from '../../components/RevenueView';
import { C } from '../../components/theme';

export default function Earnings() {
  return <RevenueView color={C.driver} extraExports={[{ label: 'Lịch chạy & chuyến theo yêu cầu', path: (f, t) => `/api/driver/export?from=${f}&to=${t}`, file: 'lich-chay' }]} />;
}
