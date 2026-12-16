import { MaterialCommunityIcons } from '@expo/vector-icons';
import React from 'react';
import { Pressable, Text, View } from 'react-native';
import { C } from './theme';
import { Row } from './ui';

/**
 * So do ghe theo loai xe that (nhin tu tren xuong, dau xe o tren):
 *  4 cho (sedan)       : [tai xe | 1] [2 3 4]
 *  6 (SUV 7 cho)       : [tai xe | 1] [2 3 4] [5 6]
 *  9 (limousine 9)     : [tai xe | 1] [2 _ 3] [4 _ 5] [6 7 8 9]
 *  11 (limousine 11)   : [tai xe | 1] [2 _ 3] [4 _ 5] [6 _ 7] [8 9 10 11]
 *  15 (Transit 16)     : [tai xe | 1 2] [3 4 5] [6 7 8] [9 10 11] [12 13 14 15]
 * 0 = loi di.
 */
export function layoutFor(seatCount: number): number[][] {
  const L: Record<number, number[][]> = {
    4: [[-1, 1], [2, 3, 4]],
    6: [[-1, 1], [2, 3, 4], [5, 6]],
    9: [[-1, 1], [2, 0, 3], [4, 0, 5], [6, 7, 8, 9]],
    11: [[-1, 1], [2, 0, 3], [4, 0, 5], [6, 0, 7], [8, 9, 10, 11]],
    15: [[-1, 1, 2], [3, 4, 5], [6, 7, 8], [9, 10, 11], [12, 13, 14, 15]],
  };
  if (L[seatCount]) return L[seatCount];
  const rows: number[][] = [[-1, 1]];
  for (let s = 2; s <= seatCount; s += 3) rows.push([s, s + 1, s + 2].filter((x) => x <= seatCount));
  return rows;
}

export function SeatMap({ seatCount, taken, selected, onToggle, disabled }: {
  seatCount: number; taken: Set<number>; selected: number[]; onToggle?: (seat: number) => void; disabled?: boolean;
}) {
  const rows = layoutFor(seatCount);
  return (
    <View style={{ alignItems: 'center' }}>
      <View style={{ borderWidth: 2, borderColor: C.border, borderRadius: 28, borderTopLeftRadius: 44, borderTopRightRadius: 44,
        paddingVertical: 18, paddingHorizontal: 14, backgroundColor: '#fafbfc', gap: 10 }}>
        {rows.map((r, i) => (
          <Row key={i} style={{ gap: 10, justifyContent: r.length === 2 ? 'space-between' : 'center' }}>
            {r.map((seat, j) => {
              if (seat === -1) return (
                <View key={j} style={{ width: 50, height: 50, alignItems: 'center', justifyContent: 'center' }}>
                  <MaterialCommunityIcons name="steering" size={30} color={C.muted} />
                </View>);
              if (seat === 0) return <View key={j} style={{ width: 22 }} />;
              const isTaken = taken.has(seat);
              const sel = selected.includes(seat);
              return (
                <Pressable key={j} disabled={disabled || isTaken || !onToggle} onPress={() => onToggle?.(seat)}
                  style={{ width: 50, height: 50, borderRadius: 12, borderWidth: 1.5, alignItems: 'center', justifyContent: 'center',
                    borderColor: sel ? C.seatMine : isTaken ? C.seatTaken : '#b7c0cd',
                    backgroundColor: sel ? C.seatMine : isTaken ? C.seatTaken : C.seatFree }}>
                  <MaterialCommunityIcons name="seat-passenger" size={18} color={sel ? '#fff' : isTaken ? '#98a2b3' : C.sub} />
                  <Text style={{ fontSize: 11, fontWeight: '800', color: sel ? '#fff' : isTaken ? '#98a2b3' : C.text }}>{seat}</Text>
                </Pressable>
              );
            })}
          </Row>
        ))}
      </View>
      <Row style={{ gap: 16, marginTop: 12 }}>
        {[['Còn trống', C.seatFree, '#b7c0cd'], ['Đã đặt', C.seatTaken, C.seatTaken], ['Đang chọn', C.seatMine, C.seatMine]].map(([l, bg, b]) => (
          <Row key={l} style={{ gap: 6 }}>
            <View style={{ width: 16, height: 16, borderRadius: 4, backgroundColor: bg, borderWidth: 1.5, borderColor: b }} />
            <Text style={{ color: C.sub, fontSize: 12.5 }}>{l}</Text>
          </Row>
        ))}
      </Row>
    </View>
  );
}
