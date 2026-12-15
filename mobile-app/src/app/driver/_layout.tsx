import React from 'react';
import { AreaTabs } from '../../components/AreaTabs';
import { C } from '../../components/theme';

/** Giao dien TAI XE: chuyen cua nha xe minh hom nay, soat ve, chia se vi tri xe. */
export default function DriverTabs() {
  return (
    <AreaTabs area="driver" color={C.driver} tabs={[
      { name: 'index', title: 'Chuyến của tôi', icon: '🚌' },
      { name: 'account', title: 'Tài khoản', icon: '👤' },
    ]} />
  );
}
