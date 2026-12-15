# 🚌 Đặt Vé Xe: nền tảng vé xe khách liên tỉnh và xe ghép thời gian thực

Hệ thống **microservices** (Java 17 + Spring Boot 3.5 + Spring Cloud) kèm **app mobile iOS/Android/Web** (Expo + React Native):

- **Vé xe khách liên tỉnh**: tìm chuyến, chọn ghế **theo chặng** trên sơ đồ ghế **cập nhật trực tiếp**, giữ ghế 10 phút, thanh toán, vé điện tử QR, hủy và hoàn tiền.
- **Theo dõi xe trực tiếp**: vị trí GPS trên bản đồ, **ETA từng điểm dừng**, báo trễ.
- **Xe ghép nội thành**: ghép khách **cùng hướng**, điểm đón **trong bán kính 3 km** hoặc **nằm trên đường đi** (lệch ≤ 2 km), không để ai đi vòng quá xa.
- **Phí nền tảng**: phí dịch vụ thu từ khách, hoa hồng tính trên nhà xe, báo cáo đối soát doanh thu.

> 🗺️ Bản đồ mã nguồn (mindmap, ai gọi ai, luồng Saga, bảng endpoint) nằm ở **[docs/SYSTEM_MAP.md](docs/SYSTEM_MAP.md)**. Đọc file này trước.

---

## Kiến trúc

```mermaid
flowchart LR
  APP[📱 App mobile/web<br/>Expo React Native] -->|REST + JWT| GW
  APP <-->|WebSocket STOMP| GW
  GW[API Gateway :8000<br/>JWT, rate limit, circuit breaker] --> U[user-service]
  GW --> T[trip-service]
  GW --> B[booking-service]
  GW --> P[payment-service]
  GW --> TR[tracking-service]
  GW --> RT[realtime-service]
  GW --> RP[ridepool-service]
  B -- Feign: báo giá --> T
  TR -- Feign: lộ trình --> T
  T & B & P & RP -- Outbox --> K[(Kafka)]
  K --> B & P & N[notification-service] & RT
  TR -- vị trí GPS --> K
  B & TR --> R[(Redis)]
  U & T & B & P & N & RP --> DB[(MySQL 8.4<br/>DB riêng mỗi service)]
  D[Eureka :8761] -.service discovery.- GW
```

| Service | Cổng | Vai trò |
|---|---|---|
| api-gateway | 8000 | Cổng vào duy nhất: xác thực JWT, chống giả mạo header, giới hạn tốc độ (Redis), circuit breaker |
| discovery-server | 8761 | Eureka |
| user-service | 8181 | Đăng ký, đăng nhập, phân quyền (khách, nhà xe, tài xế, quản trị) |
| trip-service | 8182 | Tuyến, điểm dừng, xe, lịch, sinh chuyến, **giá theo chặng / cuối tuần / lễ**, đa nhà xe |
| booking-service | 8183 | **Giữ ghế theo chặng** (Redis Lua + MySQL), Saga đặt vé, hủy, đối soát doanh thu |
| payment-service | 8184 | Cổng thanh toán giả lập (chữ ký HMAC-SHA512 như VNPay), IPN, hoàn tiền |
| notification-service | 8185 | Email vé kèm QR (Mailpit), thông báo trong app |
| tracking-service | 8186 | Nhận GPS, Redis GEO, **ETA**, giả lập xe chạy |
| realtime-service | 8187 | WebSocket STOMP: đẩy ghế, vị trí xe, trạng thái đơn, xe ghép |
| ridepool-service | 8188 | **Thuật toán ghép xe**, mô phỏng đo hiệu quả |

## Điểm kỹ thuật nổi bật

1. **Không bán trùng ghế, kể cả khi bán theo chặng.** Mỗi ghế giữ một **bitmask chặng** (chặng k = điểm k → k+1). Hai lớp kiểm tra:
   - Redis **Lua script** (nguyên tử) giữ ghế nhanh, mỗi lượt giữ có TTL riêng (`HEXPIRE`).
   - MySQL (InnoDB khóa dòng) `UPDATE ... WHERE (sold_mask & :mask) = 0` là nguồn sự thật. Redis chỉ cập nhật **sau khi commit** DB.
   - Test: **500 luồng tranh cùng 1 ghế → đúng 1 luồng thành công** (Testcontainers Redis thật).
2. **Saga theo kiểu choreography + Transactional Outbox.** Booking → Payment → Booking/Notification qua Kafka. Sự kiện được ghi **cùng transaction** với dữ liệu (outbox, `FOR UPDATE SKIP LOCKED`). Consumer chống xử lý lặp (bảng `processed_events`), retry 3 lần rồi đẩy sang **DLT**. Có bù trừ khi mất ghế, hết hạn giữ ghế hoặc thanh toán trễ.
3. **Idempotency.** Header `Idempotency-Key` khi đặt vé: bấm hai lần hoặc mạng chập chờn vẫn chỉ tạo một đơn. IPN thanh toán gửi lặp trả mã `02`.
4. **Realtime chịu tải.** Kafka → realtime-service (mỗi instance một consumer group để fan-out). Gộp cập nhật ghế theo lô 200 ms, giới hạn vị trí xe 1 tin/giây/chuyến. JWT được kiểm tra ngay khi STOMP CONNECT, chặn SUBSCRIBE trái phép.
5. **ETA.** Chiếu vị trí GPS lên lộ trình, tốc độ làm mượt bằng EMA, chỉ báo trễ sau khi xe đã khởi hành.
6. **Thuật toán ghép xe (Dial-a-Ride).** Lọc ba tầng từ rẻ đến đắt:
   1. `GridIndex` (lưới khoảng 1 km).
   2. Cùng hướng (cosine ≥ 0.7) **và** điểm đón cách một điểm dừng ≤ 3 km hoặc nằm trong hành lang 2 km quanh lộ trình.
   3. **Insertion heuristic** O(n³) thử mọi vị trí đón và trả, với ràng buộc sức chứa, khung giờ đón và đi vòng ≤ 1.4 × đi thẳng + 5 phút.

   Phân công theo lô bằng **Greedy** hoặc **Hungarian (Kuhn-Munkres)**. Khi chạy nhiều instance, chỉ một instance ghép tại một thời điểm nhờ dòng khóa `SELECT ... FOR UPDATE SKIP LOCKED` (tự nhả khi commit). Id lộ trình được cấp bằng bảng đếm `LAST_INSERT_ID(v+1)` vì MySQL không có SEQUENCE, và optimistic lock trên lộ trình.

### Số liệu đo được

**Mô phỏng xe ghép** (`GET /api/ridepool/simulate/compare`, 1.000 khách trong 60 phút, 7 điểm nóng TP.HCM):

| Chiến lược | Số xe cần (không ghép: 1.000) | Giảm xe | Giảm km | Khách đi chung | Đi vòng TB |
|---|---|---|---|---|---|
| Greedy, ghép ngay | 361 | 63,9% | 47,1% | 95,0% | 16,7% |
| Hungarian, lô 30 s | 360 | 64,0% | 46,9% | 94,9% | 17,0% |
| Hungarian, lô 120 s | **351** | **64,9%** | 46,9% | 96,2% | 18,0% |

**Test:** 36 test tự động (unit + tích hợp Testcontainers), chạy trên GitHub Actions cùng job typecheck và build app mobile.

---

## Chạy nhanh bằng Docker

Yêu cầu: Docker Desktop.

```bash
docker compose --profile apps up --build -d     # hạ tầng + 10 service
docker compose ps                                # đợi tất cả "healthy" / "running" (~1-2 phút)
```

| Địa chỉ | Là gì |
|---|---|
| http://localhost:8000 | API Gateway (mọi API đi qua đây) |
| http://localhost:8761 | Eureka dashboard |
| http://localhost:8025 | Mailpit: xem email vé có mã QR |
| `/swagger-ui.html` trên từng service khi chạy dev (vd http://localhost:8183/swagger-ui.html) | Tài liệu API (OpenAPI) |

Thêm `--profile observability` (Zipkin :9411, Prometheus :9090, Grafana :3000) hoặc `--profile tools` (Kafka UI :8090).

**Tài khoản demo** (mật khẩu `Demo@1234`): `khach@datvexe.vn` (khách), `khach2@datvexe.vn` (khách), `nhaxe@datvexe.vn` (nhà xe), `taixe@datvexe.vn` (tài xế), `admin@datvexe.vn` (quản trị).

### Chạy service từ IDE (dev)

```bash
docker compose up -d                  # chỉ hạ tầng: mysql (cổng 3308), redis (cổng 6380), kafka (9094), mailpit
./mvnw -B install -DskipTests
# rồi chạy lần lượt: discovery-server → api-gateway → các service (main class *Application)
```

---

## 📱 App mobile (iOS, Android, Web)

Một mã nguồn TypeScript trong [`mobile-app/`](mobile-app), dùng Expo SDK 58 + Expo Router.

```bash
cd mobile-app
npm install
npx expo start          # quét QR bằng app Expo Go (iOS / Android), hoặc bấm w để mở bản web
```

- **Điện thoại thật**: điện thoại và máy tính dùng chung Wi-Fi. Ở màn đăng nhập, sửa "Máy chủ API" thành `http://<IP máy tính>:8000` (xem IP bằng `ipconfig`).
- **Android emulator**: mặc định đã là `http://10.0.2.2:8000`.
- **Build file cài đặt** (không cần Xcode hay Android Studio): `npx eas-cli build -p android --profile preview` cho ra file APK; `-p ios` cần tài khoản Apple Developer.
- **Web tĩnh**: `npx expo export --platform web` cho ra thư mục `dist/`.

Màn hình:
- Đăng nhập / đăng ký
- Tìm chuyến
- **Chọn ghế realtime**: ghế người khác vừa giữ đổi màu ngay
- Đơn vé: đếm ngược thời gian giữ ghế, thanh toán, **vé QR**, hủy và hoàn tiền
- **Bản đồ theo dõi xe** + ETA, có nút giả lập xe chạy
- **Xe ghép**: chạm bản đồ chọn điểm đón và trả, báo giá đi riêng / đi ghép, xem lộ trình chung xe với ETA từng điểm
- Mô phỏng thuật toán ghép xe
- **4 giao diện riêng theo vai trò** (cả mobile lẫn web, đăng nhập xong tự vào đúng giao diện, vào nhầm khu sẽ bị chuyển về):
  - **Khách hàng** (`/`, màu xanh ngọc): tìm chuyến, vé của tôi, xe ghép, tài khoản
  - **Nhà xe** (`/operator`, màu xanh dương): tổng quan, chuyến xe (hủy chuyến), doanh thu, quản lý tuyến / xe / lịch chạy; chỉ thấy dữ liệu nhà xe mình
  - **Tài xế** (`/driver`, màu cam): chuyến hôm nay / ngày mai của nhà xe mình, chia sẻ GPS thật của điện thoại, soát vé theo mã, danh sách khách theo điểm đón
  - **Quản trị** (`/admin`, màu xám): tổng quan toàn sàn và các nhà xe, chuyến xe, doanh thu theo nhà xe, điểm dừng, tài khoản nhân viên, chạy ghép xe ngay

## Kịch bản demo nhanh (5 phút)

1. App: đăng nhập `khach@`, tìm **TP.HCM → Lâm Đồng**, mở một chuyến, chọn ghế.
2. Cùng lúc, đăng nhập `khach2@` trên máy khác (hoặc trình duyệt khác) mở **cùng chuyến**. Ghế người kia giữ đổi màu vàng ngay lập tức.
3. Thanh toán qua cổng demo. Đơn chuyển sang **Đã xuất vé** kèm QR (do Saga đẩy về qua WebSocket), email có QR xuất hiện ở Mailpit.
4. Bấm **Theo dõi xe**, rồi **Giả lập xe chạy**: xe di chuyển trên bản đồ, ETA cập nhật.
5. Tab **Xe ghép**: hai tài khoản đặt từ hai điểm gần nhau đi cùng hướng. Trong khoảng 15 giây, cả hai được ghép **chung một xe**, mỗi người thấy giờ xe đến đón của mình.

---

## Cấu trúc thư mục

```
common/               DTO sự kiện, JWT, tiện ích địa lý, xử lý lỗi dùng chung
common-outbox/        Transactional Outbox + idempotent consumer (auto-config)
platform/             discovery-server, api-gateway
services/             7 service nghiệp vụ (mỗi service một DB, Flyway migration)
mobile-app/           App Expo (iOS / Android / Web)
infra/                init MySQL, Prometheus, Grafana
docs/SYSTEM_MAP.md    Bản đồ hệ thống (mindmap + sơ đồ luồng)
```

## Gợi ý ghi vào CV

> **Đặt Vé Xe: nền tảng vé xe khách và xe ghép thời gian thực** (Java 17, Spring Boot 3, Spring Cloud, Kafka, Redis, MySQL, WebSocket, React Native/Expo, Docker)
> - Thiết kế hệ thống **10 microservices** (database-per-service, API Gateway + JWT, Eureka, OpenFeign + Resilience4j). Giao tiếp bất đồng bộ qua Kafka theo **Saga choreography + Transactional Outbox**, idempotent consumer, DLT.
> - Giải bài toán **bán vé theo chặng không trùng ghế** bằng bitmask chặng với hai lớp khóa: Redis Lua nguyên tử và MySQL conditional update. Kiểm chứng **500 request đồng thời → đúng 1 vé** (Testcontainers).
> - Xây dựng **sơ đồ ghế và vị trí xe realtime** (STOMP/WebSocket, gộp lô 200 ms, throttle 1 Hz, fan-out đa instance) và **ETA** từ GPS (chiếu lộ trình + EMA).
> - Cài đặt **thuật toán ghép xe** (insertion heuristic, lọc cùng hướng / bán kính 3 km / hành lang 2 km, phân công Hungarian theo lô). Mô phỏng 1.000 chuyến cho thấy **giảm 64% số xe và 47% km chạy**.
> - Phát triển **app iOS/Android/Web** một mã nguồn (Expo, TypeScript), CI GitHub Actions, đóng gói Docker Compose.
