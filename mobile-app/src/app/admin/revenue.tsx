import React from 'react';
import { RevenueView } from '../../components/RevenueView';
import { C } from '../../components/theme';

export default function AdminRevenue() {
  return <RevenueView admin color={C.admin} extraExports={[{ label: 'Vận hành: tài xế, chuyến, yêu cầu', path: (f, t) => `/api/admin/export?from=${f}&to=${t}`, file: 'van-hanh' }]} />;
}
