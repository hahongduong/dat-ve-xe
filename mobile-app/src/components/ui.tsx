import { Ionicons } from '@expo/vector-icons';
import React from 'react';
import { ActivityIndicator, Pressable, ScrollView, StyleSheet, Text, TextInput, View, type TextInputProps, type TextStyle, type ViewStyle } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { C, R, shadow } from './theme';

export type IconName = React.ComponentProps<typeof Ionicons>['name'];
export const Icon = ({ name, size = 18, color = C.sub, style }: { name: IconName; size?: number; color?: string; style?: TextStyle }) =>
  <Ionicons name={name} size={size} color={color} style={style} />;

export function Screen({ children, scroll = true, refreshControl, padded = true, bg }: {
  children: React.ReactNode; scroll?: boolean; refreshControl?: React.ReactElement; padded?: boolean; bg?: string;
}) {
  const content = [padded ? s.content : s.contentFlat];
  return (
    <SafeAreaView style={[s.screen, bg ? { backgroundColor: bg } : null]} edges={['left', 'right']}>
      {scroll
        ? <ScrollView contentContainerStyle={content} refreshControl={refreshControl as never} keyboardShouldPersistTaps="handled">{children}</ScrollView>
        : <View style={[...content, { flex: 1 }]}>{children}</View>}
    </SafeAreaView>
  );
}

export const Card = ({ children, style, onPress }: { children: React.ReactNode; style?: ViewStyle | ViewStyle[]; onPress?: () => void }) =>
  onPress
    ? <Pressable onPress={onPress} style={({ pressed }) => [s.card, style, pressed && { opacity: 0.9, transform: [{ scale: 0.995 }] }]}>{children}</Pressable>
    : <View style={[s.card, style]}>{children}</View>;

type BtnKind = 'primary' | 'accent' | 'secondary' | 'ghost' | 'danger' | 'success';
export function Button({ title, onPress, kind = 'primary', loading, disabled, style, icon, small }: {
  title: string; onPress: () => void; kind?: BtnKind; loading?: boolean; disabled?: boolean; style?: ViewStyle; icon?: IconName; small?: boolean;
}) {
  const map: Record<BtnKind, [string, string, string]> = {
    primary: [C.primary, '#fff', C.primary], accent: [C.accent, '#fff', C.accent], danger: [C.danger, '#fff', C.danger],
    success: [C.ok, '#fff', C.ok], secondary: [C.card, C.primary, C.primary], ghost: ['transparent', C.sub, C.border],
  };
  const [bg, fg, border] = map[kind];
  const off = disabled || loading;
  return (
    <Pressable onPress={off ? undefined : onPress} accessibilityRole="button"
      style={({ pressed }) => [s.btn, small && s.btnSmall, { backgroundColor: bg, borderColor: border }, off && { opacity: 0.5 }, pressed && { opacity: 0.85 }, style]}>
      {loading ? <ActivityIndicator color={fg} /> : (
        <Row style={{ gap: 6, justifyContent: 'center' }}>
          {icon && <Icon name={icon} color={fg} size={small ? 15 : 18} />}
          <Text style={[s.btnText, small && { fontSize: 13 }, { color: fg }]}>{title}</Text>
        </Row>
      )}
    </Pressable>
  );
}

export function Field({ label, icon, error, hint, right, ...p }: TextInputProps & { label?: string; icon?: IconName; error?: string; hint?: string; right?: React.ReactNode }) {
  return (
    <View style={{ marginBottom: 12 }}>
      {label && <Text style={s.label}>{label}</Text>}
      <View style={[s.inputBox, error ? { borderColor: C.danger } : null]}>
        {icon && <Icon name={icon} color={C.muted} />}
        <TextInput placeholderTextColor={C.muted} autoCapitalize="none" {...p} style={[s.input, p.multiline && { minHeight: 64, textAlignVertical: 'top' }, p.style]} />
        {right}
      </View>
      {error ? <Text style={s.fieldError}>{error}</Text> : hint ? <Text style={s.hint}>{hint}</Text> : null}
    </View>
  );
}

/** O bam mo hop chon (dung cho dropdown, lich, gio). */
export function PickerBox({ label, icon, value, placeholder, onPress, error, compact }: {
  label?: string; icon?: IconName; value?: string | null; placeholder: string; onPress: () => void; error?: string; compact?: boolean;
}) {
  return (
    <View style={{ marginBottom: compact ? 0 : 12, flex: compact ? 1 : undefined }}>
      {label && <Text style={s.label}>{label}</Text>}
      <Pressable onPress={onPress} style={({ pressed }) => [s.inputBox, { paddingVertical: 11 }, error ? { borderColor: C.danger } : null, pressed && { backgroundColor: C.line }]}>
        {icon && <Icon name={icon} color={value ? C.primary : C.muted} />}
        <Text numberOfLines={1} style={{ flex: 1, fontSize: 15, color: value ? C.text : C.muted }}>{value || placeholder}</Text>
        <Icon name="chevron-down" size={16} color={C.muted} />
      </Pressable>
      {error ? <Text style={s.fieldError}>{error}</Text> : null}
    </View>
  );
}

export const Badge = ({ label, color, icon }: { label: string; color: string; icon?: IconName }) => (
  <View style={[s.badge, { backgroundColor: color + '1a' }]}>
    {icon && <Icon name={icon} size={12} color={color} />}
    <Text style={{ color, fontWeight: '600', fontSize: 12 }}>{label}</Text>
  </View>
);

export function Chip({ label, active, onPress, icon }: { label: string; active?: boolean; onPress?: () => void; icon?: IconName }) {
  return (
    <Pressable onPress={onPress} style={[s.chip, active && { backgroundColor: C.primarySoft, borderColor: C.primary }]}>
      {icon && <Icon name={icon} size={14} color={active ? C.primary : C.sub} />}
      <Text style={{ color: active ? C.primary : C.sub, fontWeight: active ? '700' : '500', fontSize: 13 }}>{label}</Text>
    </Pressable>
  );
}

export function Segmented<T extends string>({ value, options, onChange, color = C.primary }: {
  value: T; options: { value: T; label: string; icon?: IconName }[]; onChange: (v: T) => void; color?: string;
}) {
  return (
    <View style={s.seg}>
      {options.map((o) => {
        const on = o.value === value;
        return (
          <Pressable key={o.value} onPress={() => onChange(o.value)} style={[s.segItem, on && { backgroundColor: C.card, ...(shadow as object) }]}>
            <Row style={{ gap: 5, justifyContent: 'center' }}>
              {o.icon && <Icon name={o.icon} size={15} color={on ? color : C.muted} />}
              <Text style={{ fontWeight: on ? '700' : '500', color: on ? color : C.sub, fontSize: 13.5 }}>{o.label}</Text>
            </Row>
          </Pressable>
        );
      })}
    </View>
  );
}

export const Row = ({ children, style }: { children: React.ReactNode; style?: ViewStyle | ViewStyle[] }) =>
  <View style={[{ flexDirection: 'row', alignItems: 'center' }, style as ViewStyle]}>{children}</View>;

export const KV = ({ k, v, bold, color }: { k: string; v: React.ReactNode; bold?: boolean; color?: string }) => (
  <Row style={{ justifyContent: 'space-between', paddingVertical: 5, gap: 12 }}>
    <Text style={{ color: C.sub }}>{k}</Text>
    <Text style={{ color: color ?? C.text, fontWeight: bold ? '800' : '600', fontSize: bold ? 17 : 14, flexShrink: 1, textAlign: 'right' }}>{v}</Text>
  </Row>
);

export const H1 = ({ children, color }: { children: React.ReactNode; color?: string }) =>
  <Text style={{ fontSize: 22, fontWeight: '800', color: color ?? C.text }}>{children}</Text>;
export const Title = ({ children, style }: { children: React.ReactNode; style?: TextStyle }) => <Text style={[s.title, style]}>{children}</Text>;
export const Muted = ({ children, style }: { children: React.ReactNode; style?: TextStyle | TextStyle[] }) =>
  <Text style={[{ color: C.muted, fontSize: 13 }, style as TextStyle]}>{children}</Text>;
export const ErrorText = ({ error }: { error?: string | null }) => (error ? (
  <View style={s.errorBox}><Icon name="alert-circle" color={C.danger} /><Text style={{ color: C.danger, flex: 1 }}>{error}</Text></View>
) : null);
export const Loading = () => <ActivityIndicator style={{ marginTop: 40 }} color={C.primary} size="large" />;
export const Empty = ({ text, icon = 'file-tray-outline', children }: { text: string; icon?: IconName; children?: React.ReactNode }) => (
  <View style={{ alignItems: 'center', paddingVertical: 36, gap: 10 }}>
    <View style={s.emptyIcon}><Icon name={icon} size={30} color={C.muted} /></View>
    <Text style={{ textAlign: 'center', color: C.sub, maxWidth: 300 }}>{text}</Text>
    {children}
  </View>
);
export const Divider = ({ style }: { style?: ViewStyle }) => <View style={[{ height: 1, backgroundColor: C.line, marginVertical: 10 }, style]} />;

export function Notice({ text, kind = 'info', icon }: { text: React.ReactNode; kind?: 'info' | 'warn' | 'ok' | 'danger'; icon?: IconName }) {
  const m = { info: [C.primary, C.primarySoft, 'information-circle'], warn: [C.warn, C.warnSoft, 'warning'], ok: [C.ok, C.okSoft, 'checkmark-circle'],
    danger: [C.danger, C.dangerSoft, 'alert-circle'] }[kind] as [string, string, IconName];
  return (
    <View style={[s.notice, { backgroundColor: m[1] }]}>
      <Icon name={icon ?? m[2]} color={m[0]} />
      {typeof text === 'string' ? <Text style={{ color: C.text, flex: 1, fontSize: 13.5, lineHeight: 19 }}>{text}</Text> : <View style={{ flex: 1 }}>{text}</View>}
    </View>
  );
}

export const Section = ({ title, right, children }: { title: string; right?: React.ReactNode; children?: React.ReactNode }) => (
  <View style={{ marginTop: 8, marginBottom: 4 }}>
    <Row style={{ justifyContent: 'space-between', marginBottom: 8 }}>
      <Text style={{ fontSize: 15, fontWeight: '800', color: C.text }}>{title}</Text>
      {right}
    </Row>
    {children}
  </View>
);

export const Stat = ({ label, value, icon, color = C.primary }: { label: string; value: string; icon: IconName; color?: string }) => (
  <View style={[s.card, { flex: 1, minWidth: 140, marginBottom: 0, gap: 6 }]}>
    <Row style={{ gap: 6 }}><Icon name={icon} color={color} size={16} /><Text style={{ color: C.sub, fontSize: 12.5 }}>{label}</Text></Row>
    <Text style={{ fontSize: 19, fontWeight: '800', color: C.text }}>{value}</Text>
  </View>
);

export const Avatar = ({ text, color = C.primary, size = 40 }: { text: string; color?: string; size?: number }) => (
  <View style={{ width: size, height: size, borderRadius: size / 2, backgroundColor: color + '1f', alignItems: 'center', justifyContent: 'center' }}>
    <Text style={{ color, fontWeight: '800', fontSize: size * 0.38 }}>{text}</Text>
  </View>
);

export const Check = ({ checked, label, onPress }: { checked: boolean; label: React.ReactNode; onPress: () => void }) => (
  <Pressable onPress={onPress} style={{ flexDirection: 'row', gap: 10, alignItems: 'flex-start', paddingVertical: 6 }}>
    <Icon name={checked ? 'checkbox' : 'square-outline'} size={22} color={checked ? C.primary : C.muted} />
    {typeof label === 'string' ? <Text style={{ flex: 1, color: C.text, lineHeight: 20 }}>{label}</Text> : <View style={{ flex: 1 }}>{label}</View>}
  </Pressable>
);

/** Thanh duoi co dinh (tong tien + nut hanh dong). */
export const BottomBar = ({ children }: { children: React.ReactNode }) => (
  <View style={s.bottomBar}><View style={{ width: '100%', maxWidth: 760, alignSelf: 'center', flexDirection: 'row', alignItems: 'center', gap: 12 }}>{children}</View></View>
);

export const s = StyleSheet.create({
  screen: { flex: 1, backgroundColor: C.bg },
  content: { padding: 16, paddingBottom: 48, width: '100%', maxWidth: 760, alignSelf: 'center' },
  contentFlat: { paddingBottom: 48, width: '100%', maxWidth: 760, alignSelf: 'center' },
  card: { backgroundColor: C.card, borderRadius: R.lg, padding: 16, marginBottom: 12, borderWidth: 1, borderColor: C.border, ...(shadow as object) },
  btn: { paddingVertical: 13, paddingHorizontal: 18, borderRadius: R.md, alignItems: 'center', borderWidth: 1.5 },
  btnSmall: { paddingVertical: 8, paddingHorizontal: 12, borderRadius: R.sm },
  btnText: { fontWeight: '700', fontSize: 15 },
  label: { color: C.sub, marginBottom: 6, fontSize: 13, fontWeight: '600' },
  inputBox: { flexDirection: 'row', alignItems: 'center', gap: 10, backgroundColor: C.card, borderWidth: 1, borderColor: C.border, borderRadius: R.md, paddingHorizontal: 12 },
  input: { flex: 1, paddingVertical: 11, fontSize: 15, color: C.text, outlineStyle: 'none' } as unknown as TextStyle,
  fieldError: { color: C.danger, fontSize: 12.5, marginTop: 4 },
  hint: { color: C.muted, fontSize: 12.5, marginTop: 4 },
  badge: { paddingHorizontal: 8, paddingVertical: 3, borderRadius: 99, alignSelf: 'flex-start', flexDirection: 'row', alignItems: 'center', gap: 4 },
  chip: { flexDirection: 'row', alignItems: 'center', gap: 5, paddingHorizontal: 12, paddingVertical: 7, borderRadius: 99, borderWidth: 1, borderColor: C.border, backgroundColor: C.card },
  seg: { flexDirection: 'row', backgroundColor: '#e9edf3', borderRadius: R.md, padding: 3, marginBottom: 12 },
  segItem: { flex: 1, paddingVertical: 9, borderRadius: R.sm + 2 },
  title: { fontSize: 16, fontWeight: '800', color: C.text, marginBottom: 6 },
  errorBox: { flexDirection: 'row', gap: 8, alignItems: 'flex-start', backgroundColor: C.dangerSoft, padding: 10, borderRadius: R.sm, marginVertical: 8 },
  notice: { flexDirection: 'row', gap: 8, alignItems: 'flex-start', padding: 12, borderRadius: R.md, marginBottom: 12 },
  emptyIcon: { width: 64, height: 64, borderRadius: 32, backgroundColor: C.line, alignItems: 'center', justifyContent: 'center' },
  bottomBar: { backgroundColor: C.card, borderTopWidth: 1, borderColor: C.border, paddingHorizontal: 16, paddingVertical: 12 },
});
