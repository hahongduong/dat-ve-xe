import React, { useState } from 'react';
import { Pressable, Text, TextInput, View } from 'react-native';
import { Chips, errMsg, useLoad } from '../../components/admin';
import { C, R } from '../../components/theme';
import { Button, Card, Empty, ErrorText, Field, Loading, Muted, Row, Screen, Title, s } from '../../components/ui';
import { api } from '../../lib/api';
import { duration, vnd } from '../../lib/format';

type Draft = { stopId: number; minutes: string; km: string };

export default function RoutesScreen() {
  const routes = useLoad(() => api.adminRoutes());
  const stops = useLoad(() => api.stops());
  const [open, setOpen] = useState<number | null>(null);

  const [code, setCode] = useState('');
  const [name, setName] = useState('');
  const [price, setPrice] = useState('1500');
  const [province, setProvince] = useState<string | null>(null);
  const [draft, setDraft] = useState<Draft[]>([]);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const provinces = Array.from(new Set((stops.data ?? []).map((x) => x.province))).sort();
  const stopName = (id: number) => stops.data?.find((x) => x.id === id)?.name ?? `#${id}`;
  const addStop = (id: number) => setDraft((d) => [...d, { stopId: id, minutes: d.length === 0 ? '0' : '', km: d.length === 0 ? '0' : '' }]);
  const update = (i: number, k: 'minutes' | 'km', v: string) => setDraft((d) => d.map((x, j) => (j === i ? { ...x, [k]: v } : x)));

  const save = async () => {
    if (!code.trim() || !name.trim()) return setFormError('Nhập mã và tên tuyến');
    if (draft.length < 2) return setFormError('Tuyến cần ít nhất 2 điểm dừng');
    const parsed = draft.map((x) => ({ stopId: x.stopId, minutesFromStart: Number(x.minutes), kmFromStart: Number(x.km) }));
    if (draft.some((d) => d.minutes.trim() === '' || d.km.trim() === '')
      || parsed.some((x) => Number.isNaN(x.minutesFromStart) || Number.isNaN(x.kmFromStart))) {
      return setFormError('Điền đủ số phút và km (dạng số) cho mọi điểm dừng');
    }
    for (let i = 1; i < parsed.length; i++) {
      if (parsed[i].minutesFromStart <= parsed[i - 1].minutesFromStart || parsed[i].kmFromStart <= parsed[i - 1].kmFromStart) {
        return setFormError(`Điểm ${i + 1}: số phút và km phải lớn hơn điểm trước`);
      }
    }
    setSaving(true); setFormError(null);
    try {
      await api.createRoute({ code: code.trim(), name: name.trim(), pricePerKm: Number(price), stops: parsed });
      setCode(''); setName(''); setDraft([]); await routes.reload();
    } catch (e) { setFormError(errMsg(e)); } finally { setSaving(false); }
  };

  return (
    <Screen>
      <Title>Tuyến của bạn ({routes.data?.length ?? 0})</Title>
      <ErrorText error={routes.error} />
      {routes.loading && !routes.data ? <Loading /> : routes.data?.length === 0 ? <Empty text="Chưa có tuyến nào." /> : null}
      {routes.data?.map((r) => {
        const last = r.stops[r.stops.length - 1];
        return (
          <Card key={r.id} onPress={() => setOpen(open === r.id ? null : r.id)}>
            <Row style={{ justifyContent: 'space-between' }}>
              <Text style={{ fontWeight: '700', color: C.text, flex: 1 }}>{r.name}</Text>
              <Muted>{r.code}</Muted>
            </Row>
            <Muted>
              {r.stops.length} điểm dừng · {last ? `${last.kmFromStart} km · ${duration(last.minutesFromStart)}` : ''} · {vnd(r.pricePerKm)}/km
            </Muted>
            {open === r.id && r.stops.map((st) => (
              <Row key={st.order} style={{ paddingVertical: 3, marginTop: st.order === 0 ? 8 : 0 }}>
                <Text style={{ width: 24, color: C.muted }}>{st.order + 1}.</Text>
                <Text style={{ flex: 1, color: C.text }}>{st.name} <Text style={{ color: C.muted }}>({st.province})</Text></Text>
                <Muted>+{st.minutesFromStart}′ · {st.kmFromStart} km</Muted>
              </Row>
            ))}
          </Card>
        );
      })}

      <Card style={{ marginTop: 8 }}>
        <Title>Thêm tuyến mới</Title>
        <Field label="Mã tuyến" value={code} onChangeText={setCode} placeholder="SG-DL-02" autoCapitalize="characters" />
        <Field label="Tên tuyến" value={name} onChangeText={setName} placeholder="TP.HCM - Đà Lạt" autoCapitalize="sentences" />
        <Field label="Giá mỗi km (đ)" value={price} onChangeText={setPrice} keyboardType="number-pad" />

        <Text style={{ color: C.muted, marginBottom: 6, fontSize: 13 }}>Điểm dừng theo thứ tự (phút và km tính từ điểm đầu)</Text>
        {draft.map((d, i) => (
          <Row key={i} style={{ gap: 8, marginBottom: 8 }}>
            <Text style={{ flex: 1, color: C.text }}>{i + 1}. {stopName(d.stopId)}</Text>
            <TextInput style={[s.input, { width: 70 }]} value={d.minutes} onChangeText={(v) => update(i, 'minutes', v)}
              keyboardType="number-pad" placeholder="phút" placeholderTextColor={C.muted} />
            <TextInput style={[s.input, { width: 70 }]} value={d.km} onChangeText={(v) => update(i, 'km', v)}
              keyboardType="decimal-pad" placeholder="km" placeholderTextColor={C.muted} />
            <Pressable onPress={() => setDraft((x) => x.filter((_, j) => j !== i))} accessibilityLabel="Bỏ điểm dừng">
              <Text style={{ color: C.danger, fontSize: 18, paddingHorizontal: 4 }}>✕</Text>
            </Pressable>
          </Row>
        ))}
        <View style={{ borderWidth: 1, borderColor: C.border, borderRadius: R.sm, padding: 10, marginBottom: 12 }}>
          <Chips label="Thêm điểm dừng: chọn tỉnh" value={province} onChange={setProvince}
            options={provinces.map((p) => ({ value: p, label: p }))} />
          {province && (
            <Chips label="rồi chọn điểm" value={null} onChange={addStop}
              options={(stops.data ?? []).filter((x) => x.province === province && !draft.some((d) => d.stopId === x.id))
                .map((x) => ({ value: x.id, label: x.name }))} />
          )}
        </View>
        <ErrorText error={formError} />
        <Button title="Lưu tuyến" onPress={save} loading={saving} />
      </Card>
    </Screen>
  );
}
