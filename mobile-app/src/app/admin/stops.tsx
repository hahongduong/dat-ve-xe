import React, { useState } from 'react';
import { Text } from 'react-native';
import { errMsg, useLoad } from '../../components/admin';
import { C } from '../../components/theme';
import { Button, Card, ErrorText, Field, Loading, Muted, Row, Screen, Title } from '../../components/ui';
import { api } from '../../lib/api';

export default function Stops() {
  const { data, error, loading, reload } = useLoad(() => api.stops());
  const [f, setF] = useState({ name: '', province: '', address: '', lat: '', lng: '' });
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const set = (k: keyof typeof f) => (v: string) => setF((x) => ({ ...x, [k]: v }));

  const save = async () => {
    const lat = Number(f.lat), lng = Number(f.lng);
    if (!f.name.trim() || !f.province.trim()) return setFormError('Nhập tên điểm và tỉnh');
    if (f.lat === '' || f.lng === '' || Number.isNaN(lat) || Number.isNaN(lng) || Math.abs(lat) > 90 || Math.abs(lng) > 180) {
      return setFormError('Vĩ độ / kinh độ không hợp lệ (ví dụ 10.8142, 106.7110)');
    }
    setSaving(true); setFormError(null);
    try {
      await api.createStop({ name: f.name.trim(), province: f.province.trim(), address: f.address.trim(), lat, lng });
      setF({ name: '', province: f.province, address: '', lat: '', lng: '' }); await reload();
    } catch (e) { setFormError(errMsg(e)); } finally { setSaving(false); }
  };

  const byProvince = (data ?? []).reduce<Record<string, typeof data & object>>((m, x) => {
    (m[x.province] ??= []).push(x); return m;
  }, {});

  return (
    <Screen>
      <Card>
        <Title>Thêm điểm dừng</Title>
        <Field label="Tên điểm" value={f.name} onChangeText={set('name')} placeholder="Bến xe Miền Đông mới" autoCapitalize="sentences" />
        <Field label="Tỉnh / thành" value={f.province} onChangeText={set('province')} placeholder="TP.HCM" autoCapitalize="words" />
        <Field label="Địa chỉ" value={f.address} onChangeText={set('address')} autoCapitalize="sentences" />
        <Row style={{ gap: 10 }}>
          <Field label="Vĩ độ (lat)" value={f.lat} onChangeText={set('lat')} keyboardType="numbers-and-punctuation" style={{ minWidth: 120 }} />
          <Field label="Kinh độ (lng)" value={f.lng} onChangeText={set('lng')} keyboardType="numbers-and-punctuation" style={{ minWidth: 120 }} />
        </Row>
        <Muted style={{ marginBottom: 10 }}>Mẹo: nhấp chuột phải trên Google Maps để chép tọa độ.</Muted>
        <ErrorText error={formError} />
        <Button title="Thêm điểm dừng" onPress={save} loading={saving} />
      </Card>

      <Title>Điểm dừng hiện có ({data?.length ?? 0})</Title>
      <ErrorText error={error} />
      {loading && !data ? <Loading /> : null}
      {Object.keys(byProvince).sort().map((p) => (
        <Card key={p}>
          <Text style={{ fontWeight: '700', color: C.text, marginBottom: 4 }}>{p}</Text>
          {byProvince[p].map((x) => <Muted key={x.id}>• {x.name}{x.address ? ` — ${x.address}` : ''}</Muted>)}
        </Card>
      ))}
    </Screen>
  );
}
