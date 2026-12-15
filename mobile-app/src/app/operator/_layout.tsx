import React from 'react';
import { AreaTabs } from '../../components/AreaTabs';
import { C } from '../../components/theme';

/** Giao dien NHA XE: chi thay va sua du lieu nha xe minh (backend loc theo operatorId trong JWT). */
export default function OperatorTabs() {
  return (
    <AreaTabs area="operator" color={C.operator} tabs={[
      { name: 'index', title: 'Tổng quan', icon: '📊' },
      { name: 'trips', title: 'Chuyến xe', icon: '🚌' },
      { name: 'revenue', title: 'Doanh thu', icon: '💰' },
      { name: 'manage', title: 'Quản lý', icon: '🗂️' },
      { name: 'account', title: 'Tài khoản', icon: '👤' },
    ]} />
  );
}
