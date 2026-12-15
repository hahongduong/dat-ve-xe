import React from 'react';
import { AreaTabs } from '../../components/AreaTabs';
import { C } from '../../components/theme';

/** Giao dien QUAN TRI: xem toan san, quan ly danh muc va tai khoan nhan vien. */
export default function AdminTabs() {
  return (
    <AreaTabs area="admin" color={C.admin} tabs={[
      { name: 'index', title: 'Tổng quan', icon: '📊' },
      { name: 'trips', title: 'Chuyến xe', icon: '🚌' },
      { name: 'revenue', title: 'Doanh thu', icon: '💰' },
      { name: 'stops', title: 'Điểm dừng', icon: '📍' },
      { name: 'staff', title: 'Nhân viên', icon: '👥' },
      { name: 'account', title: 'Tài khoản', icon: '👤' },
    ]} />
  );
}
