import React, { useState } from 'react';
import { Linking, RefreshControl, Text, View } from 'react-native';
import { DriverLicensePhotos } from '../../components/LicensePhotos';
import { C } from '../../components/theme';
import { Avatar, Badge, Button, Card, Divider, Empty, ErrorText, Field, KV, Muted, Notice, Row, Screen, Segmented } from '../../components/ui';
import { api } from '../../lib/api';
import { useLoad } from '../../lib/data';
import { dateTime, ddmmyyyy, initials } from '../../lib/format';

const ST: Record<string, [string, string]> = { PENDING: ['Chờ duyệt', C.warn], ACTIVE: ['Đang hoạt động', C.ok], LOCKED: ['Đã khóa', C.danger] };

/** Duyet ho so tai xe: doi chieu GPLX (hang, so, han) voi loai xe dang ky, giay to xe con han. */
export default function AdminDrivers() {
  const [filter, setFilter] = useState<'PENDING' | 'ACTIVE' | 'LOCKED'>('PENDING');
  const [note, setNote] = useState<Record<number, string>>({});
  const [msg, setMsg] = useState<{ kind: 'ok' | 'danger'; text: string } | null>(null);
  const { data, error, loading, reload } = useLoad(() => api.admin.drivers(filter), [filter]);
  const act = async (userId: number, status: 'ACTIVE' | 'LOCKED' | 'REJECTED', ok: string) => {
    setMsg(null);
    try { await api.admin.setUserStatus(userId, status, note[userId]); setMsg({ kind: 'ok', text: ok }); reload(); } catch (e) { setMsg({ kind: 'danger', text: (e as Error).message }); }
  };
  return (
    <Screen refreshControl={<RefreshControl refreshing={loading} onRefresh={reload} />}>
      <Segmented value={filter} onChange={setFilter} color={C.admin} options={[
        { value: 'PENDING', label: 'Chờ duyệt' }, { value: 'ACTIVE', label: 'Hoạt động' }, { value: 'LOCKED', label: 'Đã khóa' }]} />
      <ErrorText error={error} />
      {msg && <Notice kind={msg.kind} text={msg.text} />}
      {data?.length === 0 && <Empty icon="id-card-outline" text={filter === 'PENDING' ? 'Không có hồ sơ nào chờ duyệt.' : 'Không có tài xế.'} />}
      {data?.map((d) => (
        <Card key={d.id}>
          <Row style={{ gap: 12 }}>
            <Avatar text={initials(d.fullName)} color={C.driver} size={46} />
            <View style={{ flex: 1 }}>
              <Text style={{ fontSize: 16, fontWeight: '800', color: C.text }}>{d.fullName}</Text>
              <Muted>{d.phone} · đăng ký {dateTime(d.createdAt)}</Muted>
            </View>
            <Badge label={ST[d.status][0]} color={ST[d.status][1]} />
          </Row>
          <Divider />
          <KV k="Hạng GPLX" v={d.licenseLabel} />
          <KV k="Số GPLX" v={d.licenseNumber} />
          <KV k="Hết hạn GPLX" v={ddmmyyyy(d.licenseExpiry)} color={new Date(d.licenseExpiry) < new Date() ? C.danger : undefined} />
          <DriverLicensePhotos driverId={d.id} />
          {d.vehicles.map((v) => (
            <View key={v.id} style={{ backgroundColor: C.line, borderRadius: 10, padding: 10, marginTop: 8 }}>
              <Row style={{ justifyContent: 'space-between' }}>
                <Text style={{ fontWeight: '800', color: C.text }}>{v.plate}</Text>
                <Muted>{v.typeLabel}</Muted>
              </Row>
              <Muted>{v.brandModel}{v.manufactureYear ? ` · ${v.manufactureYear}` : ''} · ĐK đến {ddmmyyyy(v.registrationExpiry)} · BH đến {ddmmyyyy(v.insuranceExpiry)}</Muted>
              {v.issue ? <Text style={{ color: C.danger, fontSize: 12.5, marginTop: 4 }}>⚠ {v.issue}</Text> : <Text style={{ color: C.ok, fontSize: 12.5, marginTop: 4 }}>GPLX phù hợp loại xe</Text>}
            </View>
          ))}
          <Field value={note[d.userId] ?? ''} onChangeText={(v) => setNote({ ...note, [d.userId]: v })} placeholder="Ghi chú cho tài xế (lý do từ chối / khóa)" style={{ marginTop: 8 }} />
          <Row style={{ gap: 8, flexWrap: 'wrap' }}>
            {d.status !== 'ACTIVE' && <Button small kind="success" icon="checkmark" title="Duyệt hồ sơ" onPress={() => act(d.userId, 'ACTIVE', `Đã duyệt tài xế ${d.fullName}`)} />}
            {d.status === 'PENDING' && <Button small kind="ghost" title="Từ chối" onPress={() => act(d.userId, 'REJECTED', `Đã từ chối hồ sơ ${d.fullName}`)} />}
            {d.status === 'ACTIVE' && <Button small kind="danger" icon="lock-closed" title="Khóa" onPress={() => act(d.userId, 'LOCKED', `Đã khóa tài xế ${d.fullName}`)} />}
            <Button small kind="secondary" icon="call" title="Gọi" onPress={() => Linking.openURL(`tel:${d.phone}`)} />
          </Row>
        </Card>
      ))}
    </Screen>
  );
}
