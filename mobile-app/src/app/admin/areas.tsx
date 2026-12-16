import React, { useState } from 'react';
import { Pressable, RefreshControl, ScrollView, Text, View } from 'react-native';
import { Select } from '../../components/Select';
import { Sheet } from '../../components/Sheet';
import { C } from '../../components/theme';
import { Badge, Button, Card, Check, ErrorText, Field, Icon, Muted, Row, Screen } from '../../components/ui';
import { api } from '../../lib/api';
import { loadAreas, useLoad } from '../../lib/data';
import type { Area } from '../../lib/types';

/** Danh muc khu vuc don / tra (tai xe chon khi tao tuyen, khach chon khi tim xe). */
export default function Areas() {
  const { data, error, loading, reload } = useLoad(() => api.admin.areas(), []);
  const [edit, setEdit] = useState<Area | 'new' | null>(null);
  const provinces = [...new Set((data ?? []).map((a) => a.province))];
  return (
    <Screen refreshControl={<RefreshControl refreshing={loading} onRefresh={reload} />}>
      <Button title="Thêm khu vực" icon="add" kind="secondary" onPress={() => setEdit('new')} style={{ marginBottom: 12, borderColor: C.admin }} />
      <ErrorText error={error} />
      {provinces.map((p) => (
        <Card key={p}>
          <Row style={{ justifyContent: 'space-between', marginBottom: 6 }}>
            <Text style={{ fontWeight: '800', fontSize: 16, color: C.text }}>{p}</Text>
            <Muted>{data!.filter((a) => a.province === p).length} khu vực</Muted>
          </Row>
          {data!.filter((a) => a.province === p).map((a) => (
            <Pressable key={a.id} onPress={() => setEdit(a)} style={{ flexDirection: 'row', alignItems: 'center', gap: 10, paddingVertical: 8, borderTopWidth: 1, borderColor: C.line }}>
              <Icon name="location-outline" color={a.active ? C.admin : C.muted} />
              <View style={{ flex: 1 }}>
                <Text style={{ color: a.active ? C.text : C.muted, fontWeight: '600' }}>{a.name}</Text>
                {a.description ? <Muted style={{ fontSize: 12 }}>{a.description}</Muted> : null}
              </View>
              {!a.active && <Badge label="Ngừng" color={C.muted} />}
              <Icon name="create-outline" color={C.muted} size={16} />
            </Pressable>
          ))}
        </Card>
      ))}
      {edit && <AreaSheet area={edit === 'new' ? null : edit} provinces={provinces} onClose={() => setEdit(null)}
        onDone={() => { setEdit(null); loadAreas(true); reload(); }} />}
    </Screen>
  );
}

function AreaSheet({ area, provinces, onClose, onDone }: { area: Area | null; provinces: string[]; onClose: () => void; onDone: () => void }) {
  const [province, setProvince] = useState<string | null>(area?.province ?? provinces[0] ?? null);
  const [newProv, setNewProv] = useState('');
  const [name, setName] = useState(area?.name ?? '');
  const [desc, setDesc] = useState(area?.description ?? '');
  const [lat, setLat] = useState(area ? String(area.lat) : '');
  const [lng, setLng] = useState(area ? String(area.lng) : '');
  const [active, setActive] = useState(area?.active ?? true);
  const [err, setErr] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const submit = async () => {
    const prov = newProv.trim() || province;
    if (!prov || !name.trim() || !Number(lat) || !Number(lng)) { setErr('Nhập tỉnh, tên khu vực và tọa độ'); return; }
    setBusy(true); setErr(null);
    const body = { province: prov, name: name.trim(), description: desc.trim() || null, lat: Number(lat), lng: Number(lng), active };
    try { if (area) await api.admin.updateArea(area.id, body); else await api.admin.createArea(body); onDone(); }
    catch (e) { setErr((e as Error).message); } finally { setBusy(false); }
  };
  return (
    <Sheet visible title={area ? 'Sửa khu vực' : 'Thêm khu vực'} onClose={onClose}
      footer={<Button title="Lưu" onPress={submit} loading={busy} style={{ backgroundColor: C.admin, borderColor: C.admin }} />}>
      <ScrollView style={{ padding: 16 }}>
        <Select label="Tỉnh / thành" value={province} onChange={setProvince} options={provinces.map((p) => ({ value: p, label: p }))} />
        <Field label="Hoặc tỉnh mới" value={newProv} onChangeText={setNewProv} placeholder="vd: Tuyên Quang" autoCapitalize="words" />
        <Field label="Tên khu vực" value={name} onChangeText={setName} placeholder="vd: Mỹ Đình - Cầu Giấy" autoCapitalize="words" />
        <Field label="Mô tả (phường, địa danh)" value={desc} onChangeText={setDesc} placeholder="Bến xe Mỹ Đình, Keangnam..." autoCapitalize="sentences" />
        <Row style={{ gap: 10 }}>
          <View style={{ flex: 1 }}><Field label="Vĩ độ" value={lat} onChangeText={setLat} keyboardType="decimal-pad" placeholder="21.028" /></View>
          <View style={{ flex: 1 }}><Field label="Kinh độ" value={lng} onChangeText={setLng} keyboardType="decimal-pad" placeholder="105.78" /></View>
        </Row>
        <Check checked={active} onPress={() => setActive(!active)} label="Đang phục vụ (khách và tài xế chọn được)" />
        <ErrorText error={err} />
      </ScrollView>
    </Sheet>
  );
}
