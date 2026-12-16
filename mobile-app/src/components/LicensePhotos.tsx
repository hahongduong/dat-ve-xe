import { manipulateAsync, SaveFormat } from 'expo-image-manipulator';
import * as ImagePicker from 'expo-image-picker';
import React, { useState } from 'react';
import { Image, Modal, Platform, Pressable, Text, View } from 'react-native';
import { api } from '../lib/api';
import { useLoad } from '../lib/data';
import { dateTime } from '../lib/format';
import type { DocType, DriverDocument } from '../lib/types';
import { C, R } from './theme';
import { Button, ErrorText, Icon, Muted, Row } from './ui';

export type Photo = { uri: string; base64: string };
export const LICENSE_SIDES: { type: DocType; label: string; hint: string }[] = [
  { type: 'LICENSE_FRONT', label: 'GPLX mặt trước', hint: 'Thấy rõ ảnh chân dung, họ tên, số GPLX, hạng' },
  { type: 'LICENSE_BACK', label: 'GPLX mặt sau', hint: 'Thấy rõ hạng xe được lái và ngày hết hạn' },
];

/** Chup / chon anh roi nen: canh dai toi da 1600px, JPEG 75% (~150-400 KB), tra ve base64 de tai len. */
export async function pickPhoto(camera: boolean): Promise<Photo | null> {
  if (camera) {
    const p = await ImagePicker.requestCameraPermissionsAsync();
    if (!p.granted) throw new Error('Cần cho phép dùng camera để chụp giấy phép lái xe');
  }
  const opts: ImagePicker.ImagePickerOptions = { mediaTypes: ['images'], quality: 1 };
  const r = camera ? await ImagePicker.launchCameraAsync(opts) : await ImagePicker.launchImageLibraryAsync(opts);
  if (r.canceled || !r.assets?.[0]) return null;
  const a = r.assets[0];
  const big = Math.max(a.width, a.height) > 1600;
  const resize = big ? [{ resize: a.width >= a.height ? { width: 1600 } : { height: 1600 } }] : [];
  const m = await manipulateAsync(a.uri, resize, { compress: 0.75, format: SaveFormat.JPEG, base64: true });
  if (!m.base64) throw new Error('Không đọc được ảnh, thử ảnh khác');
  return { uri: m.uri, base64: m.base64 };
}

/** 1 o anh: xem truoc + nut chup (dien thoai) / chon tu thu vien. */
export function PhotoSlot({ label, hint, uri, onPick, error, busy }: {
  label: string; hint?: string; uri: string | null; onPick: (p: Photo) => void; error?: string; busy?: boolean;
}) {
  const [err, setErr] = useState<string | null>(null);
  const [zoom, setZoom] = useState(false);
  const pick = async (camera: boolean) => {
    setErr(null);
    try { const p = await pickPhoto(camera); if (p) onPick(p); } catch (e) { setErr((e as Error).message); }
  };
  return (
    <View style={{ marginBottom: 14 }}>
      <Text style={{ color: C.sub, fontWeight: '600', marginBottom: 6 }}>{label}</Text>
      <Pressable onPress={() => (uri ? setZoom(true) : pick(false))}
        style={{ aspectRatio: 1.58, borderRadius: R.md, borderWidth: uri ? 1 : 1.5, borderStyle: uri ? 'solid' : 'dashed',
          borderColor: error ? C.danger : uri ? C.border : C.driver, backgroundColor: uri ? '#000' : C.driver + '0d',
          alignItems: 'center', justifyContent: 'center', overflow: 'hidden' }}>
        {uri ? <Image source={{ uri }} style={{ width: '100%', height: '100%' }} resizeMode="contain" /> : (
          <View style={{ alignItems: 'center', padding: 12 }}>
            <Icon name="card-outline" size={34} color={C.driver} />
            <Text style={{ color: C.driver, fontWeight: '700', marginTop: 6 }}>Thêm ảnh {label}</Text>
            {hint ? <Muted style={{ textAlign: 'center', marginTop: 2, fontSize: 12 }}>{hint}</Muted> : null}
          </View>
        )}
      </Pressable>
      <Row style={{ gap: 8, marginTop: 8 }}>
        {Platform.OS !== 'web' && <Button small kind="secondary" icon="camera-outline" title="Chụp ảnh" onPress={() => pick(true)} loading={busy} style={{ flex: 1 }} />}
        <Button small kind="secondary" icon="images-outline" title={uri ? 'Chọn ảnh khác' : 'Chọn ảnh'} onPress={() => pick(false)} loading={busy} style={{ flex: 1 }} />
      </Row>
      {error ? <Text style={{ color: C.danger, fontSize: 12.5, marginTop: 4 }}>{error}</Text> : null}
      <ErrorText error={err} />
      {uri && <ZoomModal uri={uri} title={label} visible={zoom} onClose={() => setZoom(false)} />}
    </View>
  );
}

function ZoomModal({ uri, title, visible, onClose }: { uri: string; title: string; visible: boolean; onClose: () => void }) {
  return (
    <Modal visible={visible} transparent animationType="none" onRequestClose={onClose}>
      <Pressable onPress={onClose} style={{ flex: 1, backgroundColor: 'rgba(0,0,0,.9)', alignItems: 'center', justifyContent: 'center', padding: 16 }}>
        <Text style={{ color: '#fff', fontWeight: '700', marginBottom: 10 }}>{title} · chạm để đóng</Text>
        <Image source={{ uri }} style={{ width: '100%', maxWidth: 900, aspectRatio: 1.58 }} resizeMode="contain" />
      </Pressable>
    </Modal>
  );
}

/** Tai xe xem / thay anh GPLX da gui (tai len ngay khi chon). */
export function MyLicensePhotos() {
  const { data, error, reload } = useLoad(() => api.driver.documents(), []);
  const [busy, setBusy] = useState<DocType | null>(null);
  const [msg, setMsg] = useState<{ ok: boolean; text: string } | null>(null);
  const upload = async (type: DocType, p: Photo) => {
    setBusy(type); setMsg(null);
    try { await api.driver.uploadDocument(type, p.base64); setMsg({ ok: true, text: 'Đã lưu ảnh' }); reload(); }
    catch (e) { setMsg({ ok: false, text: (e as Error).message }); } finally { setBusy(null); }
  };
  const missing = data ? LICENSE_SIDES.filter((s) => !data.some((d) => d.type === s.type)).length : 0;
  return (
    <View>
      {missing > 0 && <Text style={{ color: C.danger, fontWeight: '600', marginBottom: 8 }}>Còn thiếu {missing} ảnh: quản trị viên chưa thể duyệt hồ sơ.</Text>}
      <ErrorText error={error} />
      {LICENSE_SIDES.map((s) => {
        const d = data?.find((x) => x.type === s.type);
        return (
          <View key={s.type}>
            <PhotoSlot label={s.label} hint={s.hint} uri={d?.dataUrl ?? null} busy={busy === s.type} onPick={(p) => upload(s.type, p)} />
            {d && <Muted style={{ marginTop: -8, marginBottom: 12, fontSize: 12 }}>Gửi lúc {dateTime(d.uploadedAt)}</Muted>}
          </View>
        );
      })}
      {msg && <Text style={{ color: msg.ok ? C.ok : C.danger, fontWeight: '600' }}>{msg.text}</Text>}
    </View>
  );
}

/** Quan tri vien xem anh GPLX cua 1 tai xe (cham de phong to). */
export function DriverLicensePhotos({ driverId }: { driverId: number }) {
  const { data, error, loading } = useLoad(() => api.admin.driverDocuments(driverId), [driverId]);
  const [zoom, setZoom] = useState<DriverDocument | null>(null);
  if (loading && !data) return <Muted>Đang tải ảnh GPLX...</Muted>;
  return (
    <View style={{ marginTop: 8 }}>
      <ErrorText error={error} />
      <Row style={{ gap: 8 }}>
        {LICENSE_SIDES.map((s) => {
          const d = data?.find((x) => x.type === s.type);
          return (
            <Pressable key={s.type} onPress={() => d && setZoom(d)} style={{ flex: 1 }}>
              <View style={{ aspectRatio: 1.58, borderRadius: R.sm, overflow: 'hidden', backgroundColor: d ? '#000' : C.line,
                alignItems: 'center', justifyContent: 'center', borderWidth: d ? 0 : 1, borderColor: C.danger, borderStyle: 'dashed' }}>
                {d?.dataUrl ? <Image source={{ uri: d.dataUrl }} style={{ width: '100%', height: '100%' }} resizeMode="cover" />
                  : <Text style={{ color: C.danger, fontSize: 12, fontWeight: '600' }}>Chưa có ảnh</Text>}
              </View>
              <Muted style={{ fontSize: 12, marginTop: 4, textAlign: 'center' }}>{s.label}{d ? ' · chạm để phóng to' : ''}</Muted>
            </Pressable>
          );
        })}
      </Row>
      {zoom?.dataUrl && <ZoomModal uri={zoom.dataUrl} title={zoom.label} visible onClose={() => setZoom(null)} />}
    </View>
  );
}
