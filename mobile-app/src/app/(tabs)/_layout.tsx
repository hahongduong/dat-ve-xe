import React from 'react';
import { AreaTabs } from '../../components/AreaTabs';
import { C } from '../../components/theme';

/** Giao dien KHACH HANG. Nha xe / quan tri vao day se bi chuyen sang giao dien cua minh. */
export default function CustomerTabs() {
  return (
    <AreaTabs area="customer" color={C.primary} tabs={[
      { name: 'index', title: 'Tìm chuyến', icon: '🔎' },
      { name: 'tickets', title: 'Vé của tôi', icon: '🎫' },
      { name: 'ride', title: 'Xe ghép', icon: '🚗' },
      { name: 'account', title: 'Tài khoản', icon: '👤' },
    ]} />
  );
}
