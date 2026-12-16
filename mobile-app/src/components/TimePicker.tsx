import React, { useState } from 'react';
import { Pressable, ScrollView, Text, View } from 'react-native';
import { Sheet } from './Sheet';
import { C } from './theme';
import { Button, PickerBox, type IconName } from './ui';

const HOURS = Array.from({ length: 24 }, (_, i) => i);
const pad = (n: number) => (n < 10 ? '0' : '') + n;

/** Chon gio: luoi gio 0-23 + phut theo buoc (mac dinh 5 phut). anyLabel: cho phep bo trong ("Gio bat ky"). */
export function TimePicker({ label, value, onChange, step = 5, anyLabel, icon = 'time-outline', compact, minHour = 0 }: {
  label?: string; value: string | null; onChange: (t: string | null) => void; step?: number; anyLabel?: string;
  icon?: IconName; compact?: boolean; minHour?: number;
}) {
  const [open, setOpen] = useState(false);
  const [h, setH] = useState<number>(value ? Number(value.slice(0, 2)) : 7);
  const [m, setM] = useState<number>(value ? Number(value.slice(3, 5)) : 0);
  const mins = Array.from({ length: 60 / step }, (_, i) => i * step);
  const cell = (on: boolean) => ({ width: '16.66%' as const, padding: 3 });
  const box = (on: boolean, dis = false) => ({ paddingVertical: 9, borderRadius: 9, alignItems: 'center' as const,
    backgroundColor: on ? C.primary : C.line, opacity: dis ? 0.3 : 1 });
  return (
    <>
      <PickerBox label={label} icon={icon} value={value ?? (anyLabel ?? null)} placeholder="Chọn giờ" onPress={() => setOpen(true)} compact={compact} />
      <Sheet visible={open} title={label ?? 'Chọn giờ'} onClose={() => setOpen(false)}
        footer={<View style={{ flexDirection: 'row', gap: 10 }}>
          {anyLabel && <Button kind="ghost" title={anyLabel} style={{ flex: 1 }} onPress={() => { onChange(null); setOpen(false); }} />}
          <Button title={`Chọn ${pad(h)}:${pad(m)}`} style={{ flex: 1 }} onPress={() => { onChange(`${pad(h)}:${pad(m)}`); setOpen(false); }} />
        </View>}>
        <ScrollView style={{ paddingHorizontal: 12 }}>
          <Text style={{ fontWeight: '700', color: C.sub, marginTop: 12, marginBottom: 6 }}>Giờ</Text>
          <View style={{ flexDirection: 'row', flexWrap: 'wrap' }}>
            {HOURS.map((x) => (
              <View key={x} style={cell(x === h)}>
                <Pressable disabled={x < minHour} onPress={() => setH(x)} style={box(x === h, x < minHour)}>
                  <Text style={{ color: x === h ? '#fff' : C.text, fontWeight: '700' }}>{pad(x)}</Text>
                </Pressable>
              </View>
            ))}
          </View>
          <Text style={{ fontWeight: '700', color: C.sub, marginTop: 12, marginBottom: 6 }}>Phút</Text>
          <View style={{ flexDirection: 'row', flexWrap: 'wrap', marginBottom: 8 }}>
            {mins.map((x) => (
              <View key={x} style={cell(x === m)}>
                <Pressable onPress={() => setM(x)} style={box(x === m)}>
                  <Text style={{ color: x === m ? '#fff' : C.text, fontWeight: '700' }}>{pad(x)}</Text>
                </Pressable>
              </View>
            ))}
          </View>
        </ScrollView>
      </Sheet>
    </>
  );
}
