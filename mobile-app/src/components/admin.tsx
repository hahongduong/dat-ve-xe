// Thanh phan dung chung cho cac man hinh quan tri (nha xe / admin).
import React, { useCallback, useEffect, useState } from 'react';
import { Alert, Platform, Pressable, Text, View } from 'react-native';
import { ApiError } from '../lib/api';
import { C, R } from './theme';

export const errMsg = (e: unknown) => (e instanceof ApiError || e instanceof Error ? e.message : String(e));

/** Nap du lieu khi vao man hinh; goi reload() sau khi them / sua. */
export function useLoad<T>(fn: () => Promise<T>, deps: unknown[] = []) {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  // eslint-disable-next-line react-hooks/exhaustive-deps
  const reload = useCallback(async () => {
    setLoading(true); setError(null);
    try { setData(await fn()); } catch (e) { setError(errMsg(e)); } finally { setLoading(false); }
  }, deps);
  useEffect(() => { reload(); }, [reload]);
  return { data, error, loading, reload };
}

/** Hoi xac nhan: Alert khong chay tren web nen dung window.confirm. */
export function confirmAsync(title: string, message: string): Promise<boolean> {
  if (Platform.OS === 'web') return Promise.resolve(window.confirm(`${title}\n\n${message}`));
  return new Promise((resolve) => Alert.alert(title, message, [
    { text: 'Không', style: 'cancel', onPress: () => resolve(false) },
    { text: 'Đồng ý', style: 'destructive', onPress: () => resolve(true) },
  ]));
}

/** Chon 1 gia tri bang cac nut (khong can thu vien picker, chay ca web lan dien thoai). */
export function Chips<V extends string | number>({ label, options, value, onChange }: {
  label?: string; options: { value: V; label: string }[]; value: V | null; onChange: (v: V) => void;
}) {
  return (
    <View style={{ marginBottom: 12 }}>
      {label ? <Text style={{ color: C.muted, marginBottom: 6, fontSize: 13 }}>{label}</Text> : null}
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 8 }}>
        {options.map((o) => {
          const on = o.value === value;
          return (
            <Pressable key={String(o.value)} onPress={() => onChange(o.value)} accessibilityRole="button"
              style={{ paddingHorizontal: 12, paddingVertical: 7, borderRadius: R.sm, borderWidth: 1,
                borderColor: on ? C.primary : C.border, backgroundColor: on ? C.primarySoft : C.card }}>
              <Text style={{ color: on ? C.primaryDark : C.text, fontWeight: on ? '700' : '500' }}>{o.label}</Text>
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

/** O so lieu cho trang tong quan. */
export const Stat = ({ label, value, color = C.text }: { label: string; value: string; color?: string }) => (
  <View style={{ flexGrow: 1, flexBasis: 150, backgroundColor: C.card, borderRadius: R.md, borderWidth: 1, borderColor: C.border, padding: 14 }}>
    <Text style={{ color: C.muted, fontSize: 13 }}>{label}</Text>
    <Text style={{ color, fontSize: 20, fontWeight: '700', marginTop: 4 }}>{value}</Text>
  </View>
);

export const TRIP_STATUS: Record<string, { label: string; color: string }> = {
  SCHEDULED: { label: 'Sắp chạy', color: '#0f766e' },
  RUNNING: { label: 'Đang chạy', color: '#2563eb' },
  COMPLETED: { label: 'Đã xong', color: '#6b7280' },
  CANCELLED: { label: 'Đã hủy', color: '#dc2626' },
};

export const STAFF_ROLE: Record<string, string> = { OPERATOR: 'Nhà xe', DRIVER: 'Tài xế', ADMIN: 'Quản trị' };
