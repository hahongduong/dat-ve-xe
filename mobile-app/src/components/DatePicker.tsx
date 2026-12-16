import React, { useMemo, useState } from 'react';
import { Pressable, Text, View } from 'react-native';
import { addDays, dayLabel, isoDate, parseDate, today } from '../lib/format';
import { Sheet } from './Sheet';
import { C } from './theme';
import { Icon, PickerBox, Row, type IconName } from './ui';

const MONTHS = ['Tháng 1', 'Tháng 2', 'Tháng 3', 'Tháng 4', 'Tháng 5', 'Tháng 6', 'Tháng 7', 'Tháng 8', 'Tháng 9', 'Tháng 10', 'Tháng 11', 'Tháng 12'];
const HEAD = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'];

/** Lich thang (thu 2 dau tuan) - chon 1 ngay trong [min, max]. Ngay le / Tet co the to mau qua `marks`. */
export function Calendar({ value, onChange, min, max, marks }: {
  value: string | null; onChange: (d: string) => void; min?: string; max?: string; marks?: Record<string, string>;
}) {
  const [cursor, setCursor] = useState(() => { const d = parseDate(value ?? today()); return new Date(d.getFullYear(), d.getMonth(), 1); });
  const cells = useMemo(() => {
    const first = new Date(cursor);
    const lead = (first.getDay() + 6) % 7;
    const start = addDays(first, -lead);
    return Array.from({ length: 42 }, (_, i) => addDays(start, i));
  }, [cursor]);
  const t = today();
  const move = (n: number) => setCursor(new Date(cursor.getFullYear(), cursor.getMonth() + n, 1));
  const canPrev = !min || isoDate(new Date(cursor.getFullYear(), cursor.getMonth(), 0)) >= min;
  const canNext = !max || isoDate(new Date(cursor.getFullYear(), cursor.getMonth() + 1, 1)) <= max;
  return (
    <View style={{ padding: 12 }}>
      <Row style={{ justifyContent: 'space-between', marginBottom: 8 }}>
        <Pressable disabled={!canPrev} onPress={() => move(-1)} hitSlop={10} style={{ opacity: canPrev ? 1 : 0.3, padding: 6 }}><Icon name="chevron-back" size={22} color={C.text} /></Pressable>
        <Text style={{ fontSize: 16, fontWeight: '800', color: C.text }}>{MONTHS[cursor.getMonth()]} {cursor.getFullYear()}</Text>
        <Pressable disabled={!canNext} onPress={() => move(1)} hitSlop={10} style={{ opacity: canNext ? 1 : 0.3, padding: 6 }}><Icon name="chevron-forward" size={22} color={C.text} /></Pressable>
      </Row>
      <View style={{ flexDirection: 'row' }}>
        {HEAD.map((h, i) => <Text key={h} style={{ flex: 1, textAlign: 'center', color: i >= 5 ? C.accent : C.muted, fontWeight: '700', fontSize: 12, paddingVertical: 6 }}>{h}</Text>)}
      </View>
      <View style={{ flexDirection: 'row', flexWrap: 'wrap' }}>
        {cells.map((d) => {
          const iso = isoDate(d);
          const inMonth = d.getMonth() === cursor.getMonth();
          const disabled = (min && iso < min) || (max && iso > max);
          const sel = iso === value;
          const mark = marks?.[iso];
          return (
            <Pressable key={iso} disabled={!!disabled} onPress={() => onChange(iso)} style={{ width: `${100 / 7}%`, aspectRatio: 1.15, padding: 2 }}>
              <View style={{ flex: 1, borderRadius: 10, alignItems: 'center', justifyContent: 'center',
                backgroundColor: sel ? C.primary : iso === t ? C.primarySoft : 'transparent', opacity: disabled ? 0.28 : inMonth ? 1 : 0.45 }}>
                <Text style={{ color: sel ? '#fff' : C.text, fontWeight: sel || iso === t ? '800' : '500', fontSize: 15 }}>{d.getDate()}</Text>
                {mark ? <View style={{ width: 5, height: 5, borderRadius: 3, backgroundColor: sel ? '#fff' : mark, marginTop: 2 }} /> : null}
              </View>
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

export function DatePicker({ label, value, onChange, min, max, placeholder = 'Chọn ngày', icon = 'calendar-outline', compact, error }: {
  label?: string; value: string | null; onChange: (d: string) => void; min?: string; max?: string; placeholder?: string;
  icon?: IconName; compact?: boolean; error?: string;
}) {
  const [open, setOpen] = useState(false);
  const quick = [today(), isoDate(addDays(new Date(), 1)), isoDate(addDays(new Date(), 2))].filter((d) => (!min || d >= min) && (!max || d <= max));
  return (
    <>
      <PickerBox label={label} icon={icon} value={value ? dayLabel(value) : null} placeholder={placeholder} onPress={() => setOpen(true)} compact={compact} error={error} />
      <Sheet visible={open} title={label ?? 'Chọn ngày'} onClose={() => setOpen(false)}>
        {quick.length > 0 && (
          <Row style={{ gap: 8, paddingHorizontal: 16, paddingTop: 12 }}>
            {quick.map((d) => (
              <Pressable key={d} onPress={() => { onChange(d); setOpen(false); }}
                style={{ paddingHorizontal: 12, paddingVertical: 7, borderRadius: 99, borderWidth: 1, borderColor: d === value ? C.primary : C.border, backgroundColor: d === value ? C.primarySoft : C.card }}>
                <Text style={{ color: d === value ? C.primary : C.sub, fontWeight: '600', fontSize: 13 }}>{dayLabel(d).split(',')[0]}</Text>
              </Pressable>
            ))}
          </Row>
        )}
        <Calendar value={value} min={min} max={max} onChange={(d) => { onChange(d); setOpen(false); }} />
      </Sheet>
    </>
  );
}
