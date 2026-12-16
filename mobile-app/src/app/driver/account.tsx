import React from 'react';
import { AccountView } from '../../components/AccountView';
import { MyLicensePhotos } from '../../components/LicensePhotos';
import { C } from '../../components/theme';
import { Badge, Card, KV, Notice, Row, Title } from '../../components/ui';
import { api } from '../../lib/api';
import { useLoad } from '../../lib/data';
import { ddmmyyyy } from '../../lib/format';

export default function DriverAccount() {
  const { data: d } = useLoad(() => api.driver.me(), []);
  return (
    <AccountView>
      {d && (
        <Card>
          <Row style={{ justifyContent: 'space-between' }}>
            <Title>Hồ sơ tài xế</Title>
            <Badge label={d.status === 'ACTIVE' ? 'Đã duyệt' : d.status === 'PENDING' ? 'Chờ duyệt' : 'Đã khóa'} color={d.status === 'ACTIVE' ? C.ok : d.status === 'PENDING' ? C.warn : C.danger} />
          </Row>
          <KV k="Hạng GPLX" v={d.licenseLabel} />
          <KV k="Số GPLX" v={d.licenseNumber} />
          <KV k="Hết hạn" v={ddmmyyyy(d.licenseExpiry)} />
          <KV k="Số xe" v={d.vehicles.length} />
          <KV k="Phí sàn mỗi chuyến" v={`${Math.round(d.commissionRate * 100)}%`} />
          {d.status === 'PENDING' && <Notice kind="warn" text="Hồ sơ được duyệt sau khi quản trị viên đối chiếu ảnh 2 mặt GPLX bên dưới với thông tin bạn khai." />}
        </Card>
      )}
      {d && (
        <Card>
          <Title>Ảnh giấy phép lái xe</Title>
          <MyLicensePhotos />
        </Card>
      )}
    </AccountView>
  );
}
