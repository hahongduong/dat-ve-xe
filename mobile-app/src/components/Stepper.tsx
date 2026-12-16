import React from 'react';
import { Pressable, Text, View } from 'react-native';
import { C } from './theme';
import { Icon } from './ui';

export function Stepper({ value, onChange, min = 1, max = 9, suffix }: { value: number; onChange: (n: number) => void; min?: number; max?: number; suffix?: string }) {
  const btn = (dis: boolean) => ({ width: 36, height: 36, borderRadius: 18, borderWidth: 1.5, borderColor: dis ? C.border : C.primary,
    alignItems: 'center' as const, justifyContent: 'center' as const, opacity: dis ? 0.5 : 1 });
  return (
    <View style={{ flexDirection: 'row', alignItems: 'center', gap: 14 }}>
      <Pressable disabled={value <= min} onPress={() => onChange(value - 1)} style={btn(value <= min)}><Icon name="remove" color={C.primary} /></Pressable>
      <Text style={{ fontSize: 17, fontWeight: '800', color: C.text, minWidth: 28, textAlign: 'center' }}>{value}{suffix ? ` ${suffix}` : ''}</Text>
      <Pressable disabled={value >= max} onPress={() => onChange(value + 1)} style={btn(value >= max)}><Icon name="add" color={C.primary} /></Pressable>
    </View>
  );
}
