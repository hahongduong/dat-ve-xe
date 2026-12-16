import { router } from 'expo-router';
import React, { useState } from 'react';
import { Text, View } from 'react-native';
import { DatePicker } from '../../components/DatePicker';
import { LICENSE_SIDES, PhotoSlot, type Photo } from '../../components/LicensePhotos';
import { Select } from '../../components/Select';
import { C } from '../../components/theme';
import { Button, Card, Check, ErrorText, Field, Icon, Muted, Notice, Row, Screen, Title } from '../../components/ui';
import { emptyVehicle, validateVehicle, VehicleForm } from '../../components/VehicleForm';
import { api, ApiError } from '../../lib/api';
import type { DocType } from '../../lib/types';
import { useAuth } from '../../lib/auth';
import { useMeta } from '../../lib/data';
import { addDays, isoDate } from '../../lib/format';

const STEPS = ['Tài khoản', 'Giấy phép lái xe', 'Xe của bạn'];

/**
 * Dang ky tai xe 3 buoc. Hang GPLX phai du cho so cho cua xe (Luat TTATGTDB 2024, hieu luc 1/1/2025):
 * B <= 8 cho, D1 <= 16 cho, D2 <= 29 cho... Server kiem tra lai; ho so cho quan tri vien doi chieu ban goc.
 */
export default function DriverRegister() {
  const { registerDriver } = useAuth();
  const meta = useMeta().data;
  const [step, setStep] = useState(0);
  const [acc, setAcc] = useState({ fullName: '', phone: '', email: '', password: '' });
  const [lic, setLic] = useState({ licenseClass: '', licenseNumber: '', licenseExpiry: '' });
  const [veh, setVeh] = useState(emptyVehicle());
  const [photos, setPhotos] = useState<Partial<Record<DocType, Photo>>>({});
  const [commit, setCommit] = useState(false);
  const [errs, setErrs] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const type = meta?.vehicleTypes.find((t) => t.code === veh.type);
  const cls = meta?.licenseClasses.find((c) => c.code === lic.licenseClass);
  const licenseOk = !type || !cls || cls.value >= type.value;

  const next = () => {
    const e: Record<string, string> = {};
    if (step === 0) {
      if (acc.fullName.trim().length < 2) e.fullName = 'Nhập họ tên đúng như trên GPLX';
      if (!/^(0|\+84)\d{9}$/.test(acc.phone.replace(/\s/g, ''))) e.phone = 'Số điện thoại không hợp lệ';
      if (!/^\S+@\S+\.\S+$/.test(acc.email)) e.email = 'Email không hợp lệ';
      if (acc.password.length < 8) e.password = 'Tối thiểu 8 ký tự';
    }
    if (step === 1) {
      if (!lic.licenseClass) e.licenseClass = 'Chọn hạng GPLX';
      if (!/^\d{12}$/.test(lic.licenseNumber)) e.licenseNumber = 'Số GPLX gồm 12 chữ số';
      if (!lic.licenseExpiry) e.licenseExpiry = 'Chọn ngày hết hạn';
      for (const s of LICENSE_SIDES) if (!photos[s.type]) e[s.type] = `Cần ảnh ${s.label}`;
    }
    setErrs(e);
    if (!Object.keys(e).length) setStep(step + 1);
  };

  const submit = async () => {
    const e = validateVehicle(veh);
    if (!licenseOk) e.type = `GPLX hạng ${lic.licenseClass} không được chở ${type?.value} khách`;
    if (!commit) e.commit = 'Cần cam kết thông tin chính xác';
    setErrs(e); setError(null);
    if (Object.keys(e).length) return;
    setBusy(true);
    try {
      await registerDriver({ ...acc, phone: acc.phone.replace(/\s/g, ''), email: acc.email.trim(), ...lic,
        vehicle: { ...veh, plate: veh.plate.trim() }, commitment: true });
    } catch (x) { setError((x as Error).message); if (x instanceof ApiError) setErrs(x.fields); setBusy(false); return; }
    // Tai khoan da tao (dang nhap san) -> tai anh GPLX. Loi mang thi vao Tai khoan de tai lai, khong phai dang ky lai.
    try {
      for (const s of LICENSE_SIDES) await api.driver.uploadDocument(s.type, photos[s.type]!.base64);
      router.replace('/driver');
    } catch (x) {
      setError(`Đã tạo tài khoản nhưng chưa gửi được ảnh GPLX (${(x as Error).message}). Vào Tài khoản để tải lại ảnh.`);
      setTimeout(() => router.replace('/driver/account'), 2500);
    } finally { setBusy(false); }
  };

  return (
    <Screen>
      <Row style={{ gap: 6, marginBottom: 14 }}>
        {STEPS.map((s, i) => (
          <View key={s} style={{ flex: 1 }}>
            <View style={{ height: 4, borderRadius: 2, backgroundColor: i <= step ? C.driver : C.border }} />
            <Text style={{ fontSize: 12, marginTop: 6, color: i === step ? C.driver : C.muted, fontWeight: i === step ? '700' : '500' }}>{i + 1}. {s}</Text>
          </View>
        ))}
      </Row>

      {step === 0 && (
        <Card>
          <Field label="Họ và tên (như trên GPLX)" icon="person-outline" value={acc.fullName} onChangeText={(v) => setAcc({ ...acc, fullName: v })} autoCapitalize="words" error={errs.fullName} />
          <Field label="Số điện thoại" icon="call-outline" value={acc.phone} onChangeText={(v) => setAcc({ ...acc, phone: v })} keyboardType="phone-pad" error={errs.phone}
            hint="Khách sẽ gọi số này khi bạn đến đón" />
          <Field label="Email" icon="mail-outline" value={acc.email} onChangeText={(v) => setAcc({ ...acc, email: v })} keyboardType="email-address" error={errs.email} />
          <Field label="Mật khẩu" icon="lock-closed-outline" value={acc.password} onChangeText={(v) => setAcc({ ...acc, password: v })} secureTextEntry error={errs.password} />
          <Button title="Tiếp tục" kind="success" onPress={next} style={{ backgroundColor: C.driver, borderColor: C.driver }} />
        </Card>
      )}

      {step === 1 && (
        <Card>
          <Select label="Hạng GPLX" icon="card-outline" value={lic.licenseClass || null} error={errs.licenseClass}
            options={(meta?.licenseClasses ?? []).map((c) => ({ value: c.code, label: c.label,
              sub: c.value >= 999 ? 'Được lái mọi loại xe khách' : `Chở tối đa ${c.value} khách` }))}
            onChange={(v) => setLic({ ...lic, licenseClass: v ?? '' })} />
          <Field label="Số GPLX (12 số)" icon="barcode-outline" value={lic.licenseNumber} keyboardType="number-pad" maxLength={12}
            onChangeText={(v) => setLic({ ...lic, licenseNumber: v.replace(/\D/g, '') })} error={errs.licenseNumber} />
          <DatePicker label="Ngày hết hạn GPLX" value={lic.licenseExpiry || null} min={isoDate(addDays(new Date(), 1))} max="2045-12-31"
            onChange={(d) => setLic({ ...lic, licenseExpiry: d })} error={errs.licenseExpiry} />
          <Text style={{ fontSize: 15, fontWeight: '800', color: C.text, marginBottom: 4 }}>Ảnh giấy phép lái xe</Text>
          <Muted style={{ marginBottom: 10 }}>Chụp thẳng, đủ sáng, không lóa, thấy rõ 4 góc thẻ. Quản trị viên đối chiếu ảnh với thông tin bạn khai.</Muted>
          {LICENSE_SIDES.map((s) => (
            <PhotoSlot key={s.type} label={s.label} hint={s.hint} uri={photos[s.type]?.uri ?? null} error={errs[s.type]}
              onPick={(p) => { setPhotos({ ...photos, [s.type]: p }); setErrs({ ...errs, [s.type]: '' }); }} />
          ))}
          <Notice kind="info" text="Từ 1/1/2025: hạng B chở tối đa 8 khách, D1 tối đa 16 khách, D2 tối đa 29 khách. Hạng B1 không được kinh doanh vận tải. Quản trị viên có thể yêu cầu xem bản gốc GPLX, CCCD, đăng ký và đăng kiểm xe trước khi duyệt." />
          <Row style={{ gap: 10 }}>
            <Button title="Quay lại" kind="ghost" onPress={() => setStep(0)} style={{ flex: 1 }} />
            <Button title="Tiếp tục" onPress={next} style={{ flex: 2, backgroundColor: C.driver, borderColor: C.driver }} />
          </Row>
        </Card>
      )}

      {step === 2 && (
        <Card>
          <Title>Xe bạn sẽ chạy</Title>
          <VehicleForm value={veh} onChange={setVeh} meta={meta} errors={errs} />
          {type && cls && (
            <Notice kind={licenseOk ? 'ok' : 'danger'} text={licenseOk
              ? `GPLX hạng ${cls.code} đủ điều kiện lái ${type.label}.`
              : `GPLX hạng ${cls.code} chỉ chở tối đa ${cls.value} khách, không lái được ${type.label} (${type.value} khách). Cần hạng ${type.note?.replace('GPLX tối thiểu ', '')}.`} />
          )}
          <Check checked={commit} onPress={() => setCommit(!commit)}
            label="Tôi cam kết thông tin GPLX và giấy tờ xe là chính xác, xe đủ điều kiện kinh doanh vận tải hành khách, và đồng ý phí nền tảng 2% trên tiền mỗi chuyến khách đặt qua ứng dụng (khách không phải trả phí)." />
          {errs.commit ? <Text style={{ color: C.danger, fontSize: 12.5 }}>{errs.commit}</Text> : null}
          <ErrorText error={error} />
          <Row style={{ gap: 10, marginTop: 8 }}>
            <Button title="Quay lại" kind="ghost" onPress={() => setStep(1)} style={{ flex: 1 }} />
            <Button title="Gửi hồ sơ" onPress={submit} loading={busy} icon="paper-plane" style={{ flex: 2, backgroundColor: C.driver, borderColor: C.driver }} />
          </Row>
        </Card>
      )}
      <Row style={{ gap: 8, paddingHorizontal: 4 }}>
        <Icon name="time-outline" color={C.muted} />
        <Muted style={{ flex: 1 }}>Sau khi gửi, bạn đăng nhập được ngay để thiết lập tuyến và lịch chạy. Chuyến chỉ hiện với khách sau khi hồ sơ được duyệt và bạn bấm "Xác nhận chạy".</Muted>
      </Row>
    </Screen>
  );
}
