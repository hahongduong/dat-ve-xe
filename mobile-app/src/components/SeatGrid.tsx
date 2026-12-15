import React from 'react';
import { Pressable, Text, View } from 'react-native';
import type { Seat } from '../lib/types';
import { C } from './theme';

/**
 * So do ghe 2 day - loi di - 2 day (xe 4 ghe/hang). Trang thai ghe tinh THEO CHANG khach chon:
 * ghe chi "da ban" neu soldMask giao voi chang cua khach (cung 1 ghe co the ban cho nhieu chang khong chong nhau).
 */
export function SeatGrid({ seats, segmentMask, selected, onToggle }: {
  seats: Seat[]; segmentMask: number; selected: number[]; onToggle: (seatNo: number) => void;
}) {
  const rows: Seat[][] = [];
  for (let i = 0; i < seats.length; i += 4) rows.push(seats.slice(i, i + 4));
  const cell = (seat: Seat | undefined, key: string) => {
    if (!seat) return <View key={key} style={{ width: 46, height: 46, margin: 4 }} />;
    const mine = selected.includes(seat.seatNo);
    const sold = (seat.soldMask & segmentMask) !== 0;
    const held = !sold && (seat.heldMask & segmentMask) !== 0;
    const bg = mine ? C.seatMine : sold ? C.seatSold : held ? C.seatHeld : C.seatFree;
    const disabled = !mine && (sold || held);
    return (
      <Pressable key={key} disabled={disabled} onPress={() => onToggle(seat.seatNo)} accessibilityLabel={`Ghe ${seat.seatNo}`}
        style={{ width: 46, height: 46, margin: 4, borderRadius: 8, backgroundColor: bg, borderWidth: 1.5,
          borderColor: mine ? C.primaryDark : C.border, alignItems: 'center', justifyContent: 'center' }}>
        <Text style={{ fontWeight: '700', color: mine ? '#fff' : sold ? '#94a3b8' : C.text }}>{seat.seatNo}</Text>
      </Pressable>
    );
  };
  return (
    <View style={{ alignItems: 'center' }}>
      {rows.map((r, i) => (
        <View key={i} style={{ flexDirection: 'row' }}>
          {cell(r[0], 'a')}{cell(r[1], 'b')}<View style={{ width: 24 }} />{cell(r[2], 'c')}{cell(r[3], 'd')}
        </View>
      ))}
      <View style={{ flexDirection: 'row', marginTop: 10, gap: 12, flexWrap: 'wrap', justifyContent: 'center' }}>
        {[['Trống', C.seatFree], ['Đang giữ', C.seatHeld], ['Đã bán', C.seatSold], ['Bạn chọn', C.seatMine]].map(([l, c]) => (
          <View key={l} style={{ flexDirection: 'row', alignItems: 'center' }}>
            <View style={{ width: 14, height: 14, borderRadius: 3, backgroundColor: c, borderWidth: 1, borderColor: C.border, marginRight: 4 }} />
            <Text style={{ color: C.muted, fontSize: 12 }}>{l}</Text>
          </View>
        ))}
      </View>
    </View>
  );
}
