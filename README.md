<div align="center">

<img src="mobile-app/assets/icon.png" width="96" alt="Xe Ghép Miền Bắc" />

# 🚗 Xe Ghép Miền Bắc

**Nền tảng đặt xe ghép, xe tiện chuyến quanh Hà Nội: khách đặt chỗ, tài xế tự chạy, quản trị giám sát.**

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring_Cloud-Gateway_·_Eureka-6DB33F?logo=spring&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white)
![Kafka](https://img.shields.io/badge/Kafka-outbox-231F20?logo=apachekafka&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-giữ_ghế-DC382D?logo=redis&logoColor=white)
![Expo](https://img.shields.io/badge/Expo-React_Native-000020?logo=expo&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-6-3178C6?logo=typescript&logoColor=white)

[Tính năng](#-tính-năng) · [Ba ứng dụng](#-ba-ứng-dụng) · [Kiến trúc](#️-kiến-trúc) · [Chạy thử](#-chạy-thử) · [Demo](#-kịch-bản-demo) · [Tài liệu](#-tài-liệu)

</div>

---

## ✨ Tính năng

Thiết kế theo [khảo sát thị trường xe ghép miền Bắc](docs/KHAO_SAT_THI_TRUONG.md). Chỉ có ba vai trò: **khách hàng**, **tài xế** và **quản trị**, không có nhà xe.

<table>
<tr>
<td width="50%" valign="top">

### 🙋 Khách hàng
- Tìm chuyến với **Điểm đón** và **Điểm trả** tách riêng (tỉnh + khu vực), chọn ngày trên lịch, giờ, số người
- **Tự chọn xe** trong danh sách, có lọc và sắp xếp (không ghép tự động)
- Đi **ghép** (chọn ghế trên sơ đồ 4 / 7 / 9 / 11 / 16 chỗ) hoặc **bao xe**
- Đón tận địa chỉ, trả **tiền mặt** hoặc **online**
- Vé QR, hủy chỗ, theo dõi vị trí xe
- **Xe theo yêu cầu**: đăng chuyến lẻ với giá gợi ý, tài xế nhận
- **Không mất phí dịch vụ**

</td>
<td width="50%" valign="top">

### 🧑‍✈️ Tài xế
- Đăng ký 3 bước: tài khoản → **GPLX + ảnh 2 mặt** → xe (kiểm tra hạng GPLX đúng số chỗ)
- Tuyến, khu vực đón / trả và phụ thu
- **Kế hoạch chạy theo thứ**, **ngày nghỉ** cho người hoặc từng xe
- Chuyến chỉ hiện với khách sau khi bấm **Xác nhận chạy**
- Danh sách khách: gọi, đã đón / đã trả / không đến, thu tiền mặt, chia sẻ GPS
- Nhận khách gọi xe theo yêu cầu
- Thu nhập, đối soát, **xuất Excel**

</td>
</tr>
<tr>
<td valign="top">

### 🛡️ Quản trị
- Duyệt / từ chối / khóa tài xế, **xem ảnh GPLX** (thiếu ảnh không duyệt được)
- Giám sát chuyến và yêu cầu theo ngày
- Danh mục tỉnh, khu vực
- Thống kê toàn sàn, **xuất Excel**
- Tài khoản quản trị do hệ thống cấp, không đăng ký

</td>
<td valign="top">

### 🔒 Vận hành và an toàn
- **Phí sàn 2% mỗi chuyến, chỉ tài xế chịu**
- **Chống đặt chỗ ảo**: giới hạn request theo IP ở gateway; giới hạn đơn theo tài khoản, số lần hủy, số lần không đến
- Giữ ghế bằng Redis Lua, không bán trùng ghế
- Sự kiện qua Kafka với outbox, không mất tin
- Mỗi app chỉ đăng nhập đúng vai trò của nó

</td>
</tr>
</table>

---

## 📱 Ba ứng dụng

Một mã nguồn TypeScript trong [`mobile-app/`](mobile-app), build thành **3 app riêng** theo biến `EXPO_PUBLIC_APP_VARIANT` (xem [`app.config.js`](mobile-app/app.config.js)).

| | App | Người dùng | Nền tảng | Mã gói | Chạy thử |
|:-:|---|---|---|---|---|
| 🔵 | **Xe Ghép Miền Bắc** | Khách hàng | Android · iOS · **Web** | `vn.datvexe.khachhang` | `npm run web` → http://localhost:8081 |
| 🟢 | **Xe Ghép Tài Xế** | Tài xế | Android · iOS | `vn.datvexe.taixe` | `npm run driver` → quét QR bằng Expo Go |
| ⚫ | **Xe Ghép Quản Trị** | Quản trị | **Chỉ Web** | | `npm run admin` → http://localhost:8082 |

> [!NOTE]
> App tài xế không có bản web (cần GPS, gọi điện, nhận chuyến trên đường). Quản trị không có app điện thoại (làm việc trên máy tính).

---

## 🏗️ Kiến trúc

```mermaid
flowchart LR
    subgraph Apps["Ứng dụng"]
        C["🔵 Khách hàng<br/>Android · iOS · Web"]
        D["🟢 Tài xế<br/>Android · iOS"]
        A["⚫ Quản trị<br/>Web"]
    end

    C & D & A --> GW["API Gateway :8000<br/>JWT · giới hạn theo IP"]
    GW -.-> EU["Eureka :8761"]

    GW --> U["user-service<br/>:8181"]
    GW --> T["trip-service<br/>:8182"]
    GW --> B["booking-service<br/>:8183"]
    GW --> P["payment-service<br/>:8184"]
    GW --> TR["tracking-service<br/>:8186"]
    GW --> RT["realtime-service<br/>:8187 WebSocket"]

    U & T & B & P --> K[("Kafka<br/>outbox")]
    K --> N["notification-service<br/>:8185"]
    K --> B
    B --> R[("Redis<br/>giữ ghế")]
    U & T & B & P --> M[("MySQL<br/>mỗi service 1 DB")]
```

| Thành phần | Cổng | Vai trò |
|---|:-:|---|
| `platform/discovery-server` | 8761 | Eureka, đăng ký dịch vụ |
| `platform/api-gateway` | 8000 | Cổng vào duy nhất, kiểm tra JWT, giới hạn request theo IP |
| `services/user-service` | 8181 | Tài khoản, đăng nhập theo cổng vai trò |
| `services/trip-service` | 8182 | Tài xế, xe, tuyến, kế hoạch, chuyến, ảnh GPLX, xe theo yêu cầu, tìm kiếm |
| `services/booking-service` | 8183 | Đặt chỗ, sơ đồ ghế, phí sàn, thống kê và Excel |
| `services/payment-service` | 8184 | Thanh toán online |
| `services/notification-service` | 8185 | Email / thông báo |
| `services/tracking-service` | 8186 | Vị trí xe |
| `services/realtime-service` | 8187 | Đẩy cập nhật qua WebSocket |
| `common`, `common-outbox` | | Thư viện dùng chung, outbox Kafka |

Hạ tầng (Docker): MySQL `3308`, Redis `6380`, Kafka `9094`, Mailpit `8025`.

---

## 🚀 Chạy thử

**Cần có:** JDK 17, Node.js 20+, Docker Desktop.

**1. Hạ tầng**

```bash
docker compose up -d
```

**2. Backend**, chọn một trong hai cách:

```bash
# Cach 1: tat ca trong Docker
docker compose --profile apps up -d --build

# Cach 2: build roi chay tung service (discovery-server truoc, roi gateway, roi cac service)
./mvnw -B install -DskipTests
java -jar platform/discovery-server/target/discovery-server-1.0.0-SNAPSHOT.jar
```

**3. Ứng dụng**

```bash
cd mobile-app
npm install
npm run web      # khach hang   http://localhost:8081
npm run admin    # quan tri     http://localhost:8082
npm run driver   # tai xe, quet QR bang Expo Go
```

> [!TIP]
> Chạy trên điện thoại thật: điện thoại và máy tính dùng chung Wi-Fi. Trong app vào **Tài khoản → Máy chủ**, nhập `http://<IP máy tính>:8000`.

**Build file cài đặt và web tĩnh**

| Việc | Lệnh |
|---|---|
| APK khách hàng | `npx eas-cli build -p android --profile khach-hang-preview` |
| APK tài xế | `npx eas-cli build -p android --profile tai-xe-preview` |
| Bản phát hành | profile `khach-hang`, `tai-xe` |
| Web khách hàng | `npm run export:web` → `dist/khach-hang` |
| Web quản trị | `npm run export:admin` → `dist/quan-tri` |

### 👤 Tài khoản dùng thử

Mật khẩu chung: **`Demo@1234`**

| Vai trò | Tài khoản | Ghi chú |
|---|---|---|
| Khách hàng | `khach@datvexe.vn`, `khach2@datvexe.vn` | |
| Tài xế | `taixe@datvexe.vn` | GPLX D1, limousine 9 chỗ |
| Tài xế | `taixe2@datvexe.vn` | GPLX B |
| Tài xế | `taixe3@datvexe.vn` | GPLX B2 (mẫu cũ) |
| Tài xế | `taixemoi@datvexe.vn` | Đang chờ duyệt |
| Quản trị | `admin@datvexe.vn` | |

---

## 🎬 Kịch bản demo

1. **Tài xế** `taixe@` (app tài xế): tab **Lịch chạy**, bấm **Xác nhận chạy** chuyến Hà Nội → Ninh Bình ngày mai.
2. **Khách** `khach@` (web khách hàng): tìm Hà Nội → Ninh Bình ngày mai, 2 người. Chọn xe, chọn ghế, nhập địa chỉ đón ở Mỹ Đình, trả tiền mặt, nhận vé QR.
3. **Tài xế**: mở chuyến thấy khách, bấm gọi, **Bắt đầu đón khách**, rồi **Đã đón**, **Đã thu tiền**.
4. **Khách**: tab **Xe theo yêu cầu**, đăng chuyến Nội Bài → Bắc Ninh. Tài xế `taixe3@` thấy trong tab **Khách gọi xe** và bấm **Nhận**.
5. **Quản trị** `admin@` (web quản trị): duyệt `taixemoi@` sau khi xem ảnh GPLX; tab **Thống kê** xuất Excel. Tài xế xuất Excel ở tab **Thu nhập**.

---

## 📚 Tài liệu

| Tài liệu | Nội dung |
|---|---|
| [`docs/KHAO_SAT_THI_TRUONG.md`](docs/KHAO_SAT_THI_TRUONG.md) | Khảo sát thị trường và các quyết định sản phẩm |
| [`docs/SYSTEM_MAP.md`](docs/SYSTEM_MAP.md) | Bản đồ hệ thống: service, bảng dữ liệu, sự kiện, API |

<div align="center">
<sub>Xe ghép miền Bắc · Hà Nội · Ninh Bình · Hải Phòng · Bắc Ninh · ...</sub>
</div>
