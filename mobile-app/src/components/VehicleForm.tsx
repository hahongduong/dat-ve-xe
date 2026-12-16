import React from 'react';
import { View } from 'react-native';
import { addDays, isoDate } from '../lib/format';
import type { Meta, VehicleInput } from '../lib/types';
import { DatePicker } from './DatePicker';
import { Select } from './Select';
import { Chip, Field, Row, Title } from './ui';

export const emptyVehicle = (): VehicleInput => ({ plate: '', type: '', brandModel: '', color: '', registrationExpiry: '', insuranceExpiry: '', amenities: ['dieu_hoa'] });

/** Form thong tin xe (dung khi dang ky tai xe va khi them xe). */
export function VehicleForm({ value, onChange, meta, errors = {} }: {
  value: VehicleInput; onChange: (v: VehicleInput) => void; meta: Meta | null; errors?: Record<string, string>;
}) {
  const set = <K extends keyof VehicleInput>(k: K, v: VehicleInput[K]) => onChange({ ...value, [k]: v });
  const min = isoDate(addDays(new Date(), 1));
  return (
    <View>
      <Select label="Loại xe" icon="car-outline" value={value.type || null} placeholder="Chọn loại xe"
        options={(meta?.vehicleTypes ?? []).map((t) => ({ value: t.code, label: t.label, sub: `${t.value} chỗ khách · ${t.note}` }))}
        onChange={(v) => set('type', v ?? '')} error={errors.type} />
      <Field label="Biển số" icon="pricetag-outline" value={value.plate} onChangeText={(v) => set('plate', v.toUpperCase())} placeholder="30E-123.45"
        autoCapitalize="characters" error={errors.plate} />
      <Field label="Hãng / dòng xe" icon="construct-outline" value={value.brandModel} onChangeText={(v) => set('brandModel', v)} placeholder="Ford Transit Limousine"
        autoCapitalize="words" error={errors.brandModel} />
      <Row style={{ gap: 10 }}>
        <View style={{ flex: 1 }}><Field label="Màu xe" value={value.color ?? ''} onChangeText={(v) => set('color', v)} placeholder="Đen" autoCapitalize="words" /></View>
        <View style={{ flex: 1 }}><Field label="Năm sản xuất" value={value.manufactureYear ? String(value.manufactureYear) : ''} keyboardType="number-pad"
          onChangeText={(v) => set('manufactureYear', v ? Number(v.replace(/\D/g, '')) : undefined)} placeholder="2022" /></View>
      </Row>
      <DatePicker label="Hạn đăng kiểm" value={value.registrationExpiry || null} min={min} max="2040-12-31" onChange={(d) => set('registrationExpiry', d)}
        icon="document-text-outline" error={errors.registrationExpiry} />
      <DatePicker label="Hạn bảo hiểm TNDS" value={value.insuranceExpiry || null} min={min} max="2040-12-31" onChange={(d) => set('insuranceExpiry', d)}
        icon="shield-outline" error={errors.insuranceExpiry} />
      <Title style={{ fontSize: 14 }}>Tiện ích trên xe</Title>
      <Row style={{ flexWrap: 'wrap', gap: 8, marginBottom: 8 }}>
        {(meta?.amenities ?? []).map((a) => {
          const on = value.amenities.includes(a.code);
          return <Chip key={a.code} label={a.label} active={on} icon={on ? 'checkmark' : undefined}
            onPress={() => set('amenities', on ? value.amenities.filter((x) => x !== a.code) : [...value.amenities, a.code])} />;
        })}
      </Row>
    </View>
  );
}

export function validateVehicle(v: VehicleInput) {
  const e: Record<string, string> = {};
  if (!v.type) e.type = 'Chọn loại xe';
  if (!/^\d{2}[A-Z]{1,2}\d?-?\d{3}\.?\d{2}$/.test(v.plate.replace(/\s/g, ''))) e.plate = 'Biển số dạng 30E-123.45';
  if (!v.brandModel.trim()) e.brandModel = 'Nhập hãng / dòng xe';
  if (!v.registrationExpiry) e.registrationExpiry = 'Chọn hạn đăng kiểm';
  if (!v.insuranceExpiry) e.insuranceExpiry = 'Chọn hạn bảo hiểm';
  return e;
}
