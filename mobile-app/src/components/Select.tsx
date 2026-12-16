import React, { useMemo, useState } from 'react';
import { FlatList, Pressable, Text, TextInput, View } from 'react-native';
import { Sheet } from './Sheet';
import { C } from './theme';
import { Icon, PickerBox, type IconName } from './ui';

export type SelectOption<V> = { value: V; label: string; sub?: string; group?: string; right?: string };

/** Bo dau tieng Viet de tim "ha noi" ra "Hà Nội". */
export const fold = (s: string) => s.normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/đ/g, 'd').replace(/Đ/g, 'D').toLowerCase();

/** Dropdown co o tim kiem, nhom theo tinh / loai. */
export function Select<V extends string | number>({ label, icon, value, options, onChange, placeholder = 'Chọn', title, error, compact, clearable, clearLabel }: {
  label?: string; icon?: IconName; value: V | null | undefined; options: SelectOption<V>[]; onChange: (v: V | null) => void;
  placeholder?: string; title?: string; error?: string; compact?: boolean; clearable?: boolean; clearLabel?: string;
}) {
  const [open, setOpen] = useState(false);
  const [q, setQ] = useState('');
  const selected = options.find((o) => o.value === value);
  const filtered = useMemo(() => {
    const f = fold(q.trim());
    return f ? options.filter((o) => fold(`${o.label} ${o.sub ?? ''} ${o.group ?? ''}`).includes(f)) : options;
  }, [q, options]);
  const rows = useMemo(() => {
    const out: ({ header: string } | SelectOption<V>)[] = [];
    let g: string | undefined;
    for (const o of filtered) { if (o.group && o.group !== g) { g = o.group; out.push({ header: g }); } out.push(o); }
    return out;
  }, [filtered]);
  const close = () => { setOpen(false); setQ(''); };
  return (
    <>
      <PickerBox label={label} icon={icon} value={selected ? selected.label + (selected.group && !selected.label.includes(selected.group) ? ` · ${selected.group}` : '') : null}
        placeholder={placeholder} onPress={() => setOpen(true)} error={error} compact={compact} />
      <Sheet visible={open} title={title ?? label ?? placeholder} onClose={close}>
        {options.length > 7 && (
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 8, margin: 12, paddingHorizontal: 12, borderRadius: 10, backgroundColor: C.line }}>
            <Icon name="search" color={C.muted} />
            <TextInput autoFocus value={q} onChangeText={setQ} placeholder="Tìm kiếm..." placeholderTextColor={C.muted}
              style={{ flex: 1, paddingVertical: 10, fontSize: 15, color: C.text, outlineStyle: 'none' } as object} />
          </View>
        )}
        <FlatList data={rows} keyExtractor={(r, i) => ('header' in r ? 'h' + r.header : 'o' + String(r.value)) + i}
          keyboardShouldPersistTaps="handled" style={{ paddingHorizontal: 8 }}
          ListHeaderComponent={clearable ? (
            <Pressable onPress={() => { onChange(null); close(); }} style={{ padding: 12, flexDirection: 'row', gap: 10, alignItems: 'center' }}>
              <Icon name="apps-outline" color={C.primary} /><Text style={{ color: C.primary, fontWeight: '600' }}>{clearLabel ?? 'Tất cả'}</Text>
            </Pressable>) : undefined}
          ListEmptyComponent={<Text style={{ textAlign: 'center', color: C.muted, padding: 24 }}>Không tìm thấy</Text>}
          renderItem={({ item }) => 'header' in item ? (
            <Text style={{ paddingHorizontal: 12, paddingTop: 14, paddingBottom: 4, color: C.muted, fontWeight: '700', fontSize: 12, textTransform: 'uppercase' }}>{item.header}</Text>
          ) : (
            <Pressable onPress={() => { onChange(item.value); close(); }}
              style={({ pressed }) => ({ flexDirection: 'row', alignItems: 'center', gap: 10, padding: 12, borderRadius: 10,
                backgroundColor: item.value === value ? C.primarySoft : pressed ? C.line : 'transparent' })}>
              <View style={{ flex: 1 }}>
                <Text style={{ color: C.text, fontSize: 15, fontWeight: item.value === value ? '700' : '500' }}>{item.label}</Text>
                {item.sub ? <Text style={{ color: C.muted, fontSize: 12.5, marginTop: 2 }}>{item.sub}</Text> : null}
              </View>
              {item.right ? <Text style={{ color: C.accent, fontWeight: '600', fontSize: 12.5 }}>{item.right}</Text> : null}
              {item.value === value && <Icon name="checkmark" color={C.primary} />}
            </Pressable>
          )} />
      </Sheet>
    </>
  );
}
