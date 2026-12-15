import qrcode from 'qrcode-generator';
import React, { useMemo } from 'react';
import { View } from 'react-native';

/** Ve QR bang View thuan (khong can thu vien native) -> chay giong nhau tren iOS, Android, Web. */
export function QrCode({ value, size = 200 }: { value: string; size?: number }) {
  const rows = useMemo(() => {
    const qr = qrcode(0, 'M');
    qr.addData(value);
    qr.make();
    const n = qr.getModuleCount();
    return Array.from({ length: n }, (_, r) => Array.from({ length: n }, (_, c) => qr.isDark(r, c)));
  }, [value]);
  const cell = size / (rows.length + 2);
  return (
    <View style={{ width: size, height: size, backgroundColor: '#fff', padding: cell, alignSelf: 'center' }}>
      {rows.map((row, r) => (
        <View key={r} style={{ flexDirection: 'row' }}>
          {row.map((dark, c) => <View key={c} style={{ width: cell, height: cell, backgroundColor: dark ? '#000' : '#fff' }} />)}
        </View>
      ))}
    </View>
  );
}
