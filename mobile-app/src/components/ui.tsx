import React from 'react';
import { ActivityIndicator, Pressable, ScrollView, StyleSheet, Text, TextInput, View, type TextInputProps, type ViewStyle } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { C, R } from './theme';

export function Screen({ children, scroll = true, onRefresh }: { children: React.ReactNode; scroll?: boolean; onRefresh?: React.ReactElement }) {
  return (
    <SafeAreaView style={s.screen} edges={['left', 'right']}>
      {scroll
        ? <ScrollView contentContainerStyle={s.content} refreshControl={onRefresh as never} keyboardShouldPersistTaps="handled">{children}</ScrollView>
        : <View style={[s.content, { flex: 1 }]}>{children}</View>}
    </SafeAreaView>
  );
}

export const Card = ({ children, style, onPress }: { children: React.ReactNode; style?: ViewStyle; onPress?: () => void }) =>
  onPress
    ? <Pressable onPress={onPress} style={({ pressed }) => [s.card, style, pressed && { opacity: 0.85 }]}>{children}</Pressable>
    : <View style={[s.card, style]}>{children}</View>;

export function Button({ title, onPress, kind = 'primary', loading, disabled, style }: {
  title: string; onPress: () => void; kind?: 'primary' | 'secondary' | 'danger'; loading?: boolean; disabled?: boolean; style?: ViewStyle;
}) {
  const bg = kind === 'primary' ? C.primary : kind === 'danger' ? C.danger : C.card;
  const fg = kind === 'secondary' ? C.primary : '#fff';
  const off = disabled || loading;
  return (
    <Pressable onPress={off ? undefined : onPress} accessibilityRole="button"
      style={({ pressed }) => [s.btn, { backgroundColor: bg, borderColor: kind === 'secondary' ? C.primary : bg },
        off && { opacity: 0.5 }, pressed && { opacity: 0.8 }, style]}>
      {loading ? <ActivityIndicator color={fg} /> : <Text style={[s.btnText, { color: fg }]}>{title}</Text>}
    </Pressable>
  );
}

export const Field = ({ label, ...p }: TextInputProps & { label: string }) => (
  <View style={{ marginBottom: 12 }}>
    <Text style={s.label}>{label}</Text>
    <TextInput placeholderTextColor={C.muted} autoCapitalize="none" {...p} style={[s.input, p.style]} />
  </View>
);

export const Badge = ({ label, color }: { label: string; color: string }) => (
  <View style={[s.badge, { backgroundColor: color + '22' }]}><Text style={{ color, fontWeight: '600', fontSize: 12 }}>{label}</Text></View>
);

export const Row = ({ children, style }: { children: React.ReactNode; style?: ViewStyle }) =>
  <View style={[{ flexDirection: 'row', alignItems: 'center' }, style]}>{children}</View>;

export const KV = ({ k, v, bold }: { k: string; v: React.ReactNode; bold?: boolean }) => (
  <Row style={{ justifyContent: 'space-between', paddingVertical: 4 }}>
    <Text style={{ color: C.muted }}>{k}</Text>
    <Text style={{ color: C.text, fontWeight: bold ? '700' : '500', fontSize: bold ? 16 : 14 }}>{v}</Text>
  </Row>
);

export const Title = ({ children }: { children: React.ReactNode }) => <Text style={s.title}>{children}</Text>;
export const Muted = ({ children, style }: { children: React.ReactNode; style?: object }) => <Text style={[{ color: C.muted }, style]}>{children}</Text>;
export const ErrorText = ({ error }: { error?: string | null }) => (error ? <Text style={s.error}>{error}</Text> : null);
export const Loading = () => <ActivityIndicator style={{ marginTop: 40 }} color={C.primary} size="large" />;
export const Empty = ({ text }: { text: string }) => <Text style={{ textAlign: 'center', color: C.muted, marginTop: 32 }}>{text}</Text>;

export const s = StyleSheet.create({
  screen: { flex: 1, backgroundColor: C.bg },
  content: { padding: 16, paddingBottom: 40, width: '100%', maxWidth: 720, alignSelf: 'center' },
  card: { backgroundColor: C.card, borderRadius: R.md, padding: 14, marginBottom: 12, borderWidth: 1, borderColor: C.border },
  btn: { paddingVertical: 13, paddingHorizontal: 18, borderRadius: R.sm, alignItems: 'center', borderWidth: 1.5 },
  btnText: { fontWeight: '700', fontSize: 15 },
  label: { color: C.muted, marginBottom: 4, fontSize: 13 },
  input: { backgroundColor: C.card, borderWidth: 1, borderColor: C.border, borderRadius: R.sm, paddingHorizontal: 12, paddingVertical: 10, fontSize: 15, color: C.text },
  badge: { paddingHorizontal: 8, paddingVertical: 3, borderRadius: 99, alignSelf: 'flex-start' },
  title: { fontSize: 17, fontWeight: '700', color: C.text, marginBottom: 8 },
  error: { color: C.danger, marginVertical: 8 },
});
