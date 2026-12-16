> **Cập nhật (12/2026): chuyển sang mô hình XE GHÉP, chỉ có tài xế.** Các phần nói về nhà xe, xe khách nhiều điểm dừng và ghép xe tự động bên dưới là thiết kế cũ.
> - trip-service: `areas, drivers, vehicles, routes (+route_areas), schedules, off_days, trips, ride_requests` (migration V4/V5).
> - Trạng thái chuyến: PLANNED (khách không thấy) → OPEN (tài xế Xác nhận chạy, phát `trip.created`) → PICKING_UP → RUNNING → COMPLETED / CANCELLED (phát `trip.cancelled` nếu đã mở bán).
> - JWT claim `operatorId` = id hồ sơ tài xế. booking-service đặt 1 chặng (0→1): ghế tự xếp hoặc tự chọn, bao xe, trả **CASH** (xác nhận ngay) / **ONLINE** (Saga cũ).
> - API mới: `/api/areas, /api/meta, /api/trips/search, /api/trips/{id}/quote, /api/ride-requests/**, /api/driver/**, /api/admin/**`, `/api/bookings/availability`, `/api/bookings/manage/trips/{id}/passengers/**`, các endpoint `.../export` (xlsx). API nội bộ `/internal/drivers/**` (user-service gọi qua Feign, gateway không mở ra ngoài).
> - Phí nền tảng: chỉ tài xế chịu 2% tiền mỗi chuyến (`drivers.commission_rate` = 0.02, trip V6); khách không trả phí dịch vụ (`serviceFee` luôn 0). Bảng phí dịch vụ / hoa hồng nhà xe bên dưới là thiết kế cũ.
> - Ảnh GPLX: bảng `driver_documents` (trip V7, ảnh JPG/PNG ≤ 3 MB lưu MEDIUMBLOB). Tài xế `GET/PUT /api/driver/documents/{LICENSE_FRONT|LICENSE_BACK}` (base64), quản trị `GET /api/admin/drivers/{id}/documents`. Duyệt ACTIVE bị chặn (`MISSING_LICENSE_PHOTOS`) nếu thiếu ảnh.
> - Gateway: header `X-Client-Ip`, rate limit theo IP cho `POST /api/auth/**, /api/bookings, /api/ride-requests`.
> - ridepool-service (ghép tự động) vẫn còn trong backend nhưng app không dùng nữa.

# 🗺️ SYSTEM MAP: Bản đồ source code và luồng gọi

> Đọc file này **trước** khi đọc code. Nó cho biết file nào làm gì, service nào gọi service nào.
> Cập nhật mỗi khi xong một module. ✅ = đã xong · 🚧 = đang làm · ⏳ = chưa làm

## 1. Mindmap source code

```mermaid
mindmap
  root((dat-ve-xe))
    common ✅
    common-outbox ✅
      OutboxWriter: ghi sự kiện cùng transaction nghiệp vụ
      OutboxRelay: poll SKIP LOCKED rồi gửi Kafka
      IdempotencyGuard: bỏ qua sự kiện đã xử lý
      V0_1__outbox.sql: bảng outbox_events, processed_events
      event
        Topics: tên mọi Kafka topic
        Events: record sự kiện dùng chung
        EventJson: serialize JSON
      geo
        Geo: haversine, bearing, cosine hướng, khoảng cách tới đoạn
        GeoPoint
      web
        Headers: X-User-Id, X-User-Roles...
        ApiException
        GlobalExceptionHandler
        CurrentUser + CurrentUserResolver: đọc header thành tham số controller
      security
        JwtSupport: phát hành và xác thực JWT HS256
        Roles: CUSTOMER, OPERATOR, DRIVER, ADMIN
    platform
      discovery-server ✅
        DiscoveryServerApplication: Eureka registry
      api-gateway ✅
        JwtAuthFilter: xóa header giả mạo, verify JWT, gắn X-User-*
        GatewayConfig: KeyResolver rate limit theo user hoặc IP
        FallbackController: trả 503 khi circuit breaker mở
        application.yml: bảng định tuyến /api/** tới service
    services
      user-service ✅
        api/AuthController: register, login, me, tạo nhân viên
        service/AuthService: BCrypt, phát token
        service/DemoUserSeeder: 4 tài khoản demo
        domain/User, UserRepository
        db/migration/V1__users.sql
      trip-service ✅
        api/TripController: search, detail, quote, quản trị
        service/TripQueryService: tìm chuyến theo chặng
        service/PricingService: giá theo km, cuối tuần, lễ Tết, phí dịch vụ nền tảng
        db/migration/V3: hoa hồng theo nhà xe
        service/TripGenerator: sinh chuyến 14 ngày, ghi outbox TripCreated
        service/ManagementService: tuyến, xe, lịch, multi-tenant theo operatorId
        domain: Operator, Stop, Route, RouteStop, Bus, Schedule, Trip
        db/migration: V1 schema, V2 dữ liệu demo
      booking-service ✅
        inventory
          SegmentMask: bitmask chặng, tính overlap
          SeatHoldStore: gọi Lua trên Redis
          RedisWarmup: nạp lại sold từ MySQL
        resources/lua: hold, confirm_check, finalize, release, unsell, snapshot
        service
          BookingService: tạo đơn, hủy, sơ đồ ghế, Saga bước 1
          SagaHandler: thanh toán OK hoặc lỗi, hết hạn, mất ghế
          HoldExpiryJob: hủy đơn quá 10 phút
          RevenueService: đối soát phí nền tảng và tiền trả nhà xe
          SeatMapPublisher: gửi seat.map-changed sau commit
          AfterCommit: Redis chỉ đổi sau khi DB commit
        client/TripClient: Feign lấy giá, có circuit breaker
        messaging/BookingListeners: trip.created, payment.succeeded, payment.failed
        api/BookingController
        domain: Booking , TripInventory, Repositories
        test: SegmentMaskTest, SeatHoldStoreConcurrencyTest 500 luồng
      payment-service ✅
        service/PaymentService: tạo giao dịch, callback, hoàn tiền
        service/PaymentSigner: HMAC-SHA512 kiểu VNPay
        api/PaymentController: mock-gateway, callback/ipn, callback/return
        messaging/PaymentListeners: booking.created, booking.cancelled
      notification-service ✅
        service/NotificationService: email HTML qua Mailpit
        service/QrCodeGenerator: QR vé bằng ZXing
        messaging/NotificationListeners: booking.confirmed, booking.cancelled, ridepool.matched
        api/NotificationController: lịch sử thông báo
      tracking-service ✅
        service/TrackingService: nhận GPS, tính ETA, cache chuyến
        service/RouteProgress: chiếu GPS lên lộ trình, km đã đi
        service/LocationStore: Redis GEO + hash vị trí, EMA tốc độ
        service/BusSimulator: xe ảo chạy dọc tuyến để demo
        client/TripClient: Feign lấy điểm dừng
        api/TrackingController: locations, eta, nearby, simulate
      realtime-service ✅
        config/WebSocketConfig: STOMP /ws, backpressure
        config/StompAuthInterceptor: JWT lúc CONNECT, chặn kênh lạ
        config/SessionMetrics: gauge số kết nối
        relay/EventRelay: Kafka sang WebSocket
        relay/SeatUpdateBatcher: gom ghế mỗi 200ms
        relay/LocationThrottler: tối đa 1 vị trí mỗi giây
      ridepool-service ✅
        matching: thuần Java, không Spring
          RideRequest, Stop, Vehicle, MatchingConfig
          PoolRoute: lịch, kiểm tra ràng buộc
          InsertionHeuristic: chèn đón và trả, độ phức tạp n³
          CandidateFilter: cùng hướng, bán kính 3km, hành lang 2km
          GridIndex: chỉ mục lưới 1km
          Hungarian: phân công tối ưu
          BatchMatcher: ghép theo lô GREEDY hoặc HUNGARIAN
          TravelTimeModel, HaversineTravelTime
        sim/Simulator: mô phỏng TP.HCM và đo chỉ số
        service
          MatchingJob: chạy theo lô, khóa SKIP LOCKED, outbox
          RidePoolService: báo giá, tạo, hủy, xem chuyến
        api/RidePoolController: requests, trips, quote, simulate, compare
    mobile-app ✅ Expo: iOS, Android, Web
      src/lib
        api.ts: REST qua gateway, Idempotency-Key
        realtime.ts: STOMP dùng chung, tự kết nối lại
        auth.tsx: phiên đăng nhập, AsyncStorage
        config.ts: địa chỉ máy chủ đổi trong app
      src/components
        LeafletMap: WebView native, iframe web
        SeatGrid: ghế theo chặng
        QrCode: vẽ bằng View
      src/app: Expo Router
        login
        tabs: tìm chuyến, vé của tôi, xe ghép, tài khoản
        trip/id: chọn ghế realtime
        booking/id: đếm ngược, thanh toán, vé QR
        track/tripId: bản đồ xe, ETA
        ride/id: lộ trình xe ghép
    infra ✅
      docker-compose.yml
      mysql/init.sql: 1 DB mỗi service
      prometheus, grafana
      Dockerfile: 1 file build mọi module
    ci ✅
      .github/workflows/ci.yml: test backend, typecheck và build app, build Docker
    README.md ✅ cách chạy, demo, gợi ý CV
```

## 2. Cổng (port) của các service

| Service | Port | Database |
|---|---|---|
| discovery-server (Eureka) | 8761 | - |
| api-gateway | 8000 | Redis (rate limit) |
| user-service | 8181 | user_db |
| trip-service | 8182 | trip_db |
| booking-service | 8183 | booking_db + Redis |
| payment-service | 8184 | payment_db |
| notification-service | 8185 | notification_db |
| tracking-service | 8186 | Redis GEO |
| realtime-service | 8187 | - |
| ridepool-service | 8188 | ridepool_db |

## 3. Kafka topics (ai phát → ai nghe)

| Topic | Producer | Consumer |
|---|---|---|
| `trip.created` | trip | booking |
| `trip.cancelled` | trip (nhà xe hủy chuyến) | booking (hủy mọi vé của chuyến, vé đã trả tiền được hoàn toàn bộ) |
| `booking.created` | booking | payment, realtime |
| `booking.confirmed` | booking | notification, realtime |
| `booking.cancelled` | booking | payment (hoàn tiền), notification, realtime |
| `seat.map-changed` | booking | realtime |
| `payment.initiated` | payment | realtime |
| `payment.succeeded` / `payment.failed` | payment | booking |
| `payment.refunded` | payment | (dự phòng cho đối soát) |
| `tracking.location` | tracking | realtime |
| `ridepool.matched` | ridepool | realtime, notification |
| `ridepool.route-updated` | ridepool | realtime |

*(Các mục dưới sẽ được bổ sung theo từng module.)*

## 4. Luồng một request đi qua hệ thống

```mermaid
flowchart LR
  C[Client / Browser] -->|HTTP + Bearer JWT| GW[api-gateway :8000]
  GW -->|1. JwtAuthFilter: verify JWT, gắn X-User-*| GW
  GW -->|2. hỏi địa chỉ theo tên| EU[(discovery-server :8761)]
  GW -->|3. lb://service| S[service đích]
  S -->|CurrentUserResolver đọc X-User-*| S
```

- Đường dẫn **công khai** (không cần token): xem `JwtAuthFilter.isPublic()`.
- Phân quyền theo role do **từng service** kiểm tra: `currentUser.require(Roles.ADMIN)`.

## 5. Chi tiết từng service

### user-service (:8181)
| Endpoint | Quyền | Làm gì |
|---|---|---|
| `POST /api/auth/register` | công khai | Tạo khách hàng, trả JWT |
| `POST /api/auth/login` | công khai | Đăng nhập, trả JWT |
| `GET /api/users/me` | đã đăng nhập | Thông tin bản thân |
| `POST /api/users` | ADMIN | Tạo nhân viên nhà xe / tài xế |
| `GET /api/users` | ADMIN | Danh sách nhân viên (không gồm khách) |

Tài khoản demo (mật khẩu `Demo@1234`): `admin@`, `nhaxe@` (operatorId = 1), `taixe@`, `khach@` + `datvexe.vn`.

### trip-service (:8182)
| Endpoint | Quyền | Làm gì | Ai gọi |
|---|---|---|---|
| `GET /api/trips/search?fromProvince&toProvince&date` | công khai | Tìm chuyến **theo chặng** (lên/xuống giữa đường) | client |
| `GET /api/trips/{id}` | công khai | Chi tiết chuyến + danh sách điểm dừng (lat/lng, giờ đến) | client, tracking (ETA) |
| `GET /api/trips/{id}/quote?from&to` | công khai | Giá một ghế cho chặng from → to | booking (Feign) |
| `GET /api/stops`, `/api/operators` | công khai | Danh mục | client |
| `POST /api/stops` | ADMIN | Thêm điểm dừng | |
| `POST /api/routes`, `/api/buses`, `/api/schedules` | OPERATOR | Quản lý của nhà xe (chỉ dữ liệu của nhà xe mình) | |
| `POST /api/trips/{id}/cancel` | OPERATOR | Hủy chuyến | |
| `GET /api/manage/routes`, `/buses`, `/schedules`, `/trips?date=` | OPERATOR (nhà xe mình), ADMIN (toàn sàn) | Dữ liệu cho trang quản trị | app |
| `POST /api/manage/schedules/{id}/active?value=` | OPERATOR, ADMIN | Bật / tắt lịch chạy | app |

**Khái niệm chặng:** tuyến có các điểm dừng `0..n-1`; **chặng k** là đoạn từ điểm k tới điểm k+1. Vé từ điểm `a` tới `b` chiếm các chặng `a..b-1`.

**Outbox pattern** (`common-outbox`): service ghi `outbox_events` **cùng transaction** với dữ liệu, `OutboxRelay` gửi lên Kafka mỗi 300ms. Consumer gọi `IdempotencyGuard.firstTime(eventId)` để bỏ qua sự kiện trùng.

### booking-service (:8183): phần cốt lõi
| Endpoint | Quyền | Làm gì |
|---|---|---|
| `POST /api/bookings` (+ header `Idempotency-Key`) | đã đăng nhập | Giữ ghế 10 phút, tạo đơn `PENDING_PAYMENT` |
| `GET /api/bookings/my`, `GET /api/bookings/{id}` | chủ đơn | Xem đơn |
| `POST /api/bookings/{id}/cancel` | chủ đơn | Hủy (đã thanh toán thì hoàn tiền, chỉ trước giờ chạy 2 tiếng) |
| `GET /api/bookings/trips/{tripId}/seats?from&to` | công khai | Sơ đồ ghế cho một chặng |
| `GET /api/bookings/reports/revenue?from&to` | OPERATOR (nhà xe mình), ADMIN (toàn sàn) | Đối soát doanh thu |
| `GET /api/bookings/manage/trips/{tripId}/passengers` | DRIVER / OPERATOR (cùng nhà xe), ADMIN | Danh sách vé đã xuất của chuyến |
| `POST /api/bookings/manage/trips/{tripId}/check-in` | DRIVER / OPERATOR (cùng nhà xe), ADMIN | Soát vé theo mã, ghi giờ khách lên xe |

**Chống bán trùng: 2 lớp**

| Lớp | Ở đâu | Cơ chế |
|---|---|---|
| 1. Nhanh | Redis `seat:{trip}:{seat}` (hash) | Lua script atomic: `sold` + các field `h:<holdId>` có TTL riêng (HEXPIRE). Kiểm tra `(occupied & mask) == 0` |
| 2. Nguồn sự thật | MySQL `trip_seats.sold_mask` | `UPDATE ... WHERE (sold_mask & :mask) = 0`: chỉ 1 giao dịch thắng |

Redis chỉ được sửa **sau khi** MySQL commit (`AfterCommit`), nên không bao giờ đi trước nguồn sự thật.

**Saga đặt vé (choreography)**

```mermaid
sequenceDiagram
  participant C as Client
  participant B as booking-service
  participant R as Redis
  participant K as Kafka
  participant P as payment-service
  C->>B: POST /api/bookings
  B->>B: Feign trip-service: lấy giá
  B->>R: hold.lua (atomic, TTL 10 phút)
  B->>B: lưu PENDING_PAYMENT + outbox (1 transaction)
  B-->>K: booking.created
  K-->>P: tạo payment, link thanh toán
  P-->>K: payment.succeeded / payment.failed
  K-->>B: SagaHandler
  alt thành công
    B->>B: UPDATE có điều kiện, CONFIRMED, mã vé
    B-->>K: booking.confirmed
  else thất bại / hết hạn
    B->>R: release.lua
    B-->>K: booking.cancelled
  else trả tiền nhưng ghế đã mất
    B-->>K: booking.cancelled (refundRequired = true)
  end
```

### payment-service (:8184)
| Endpoint | Quyền | Làm gì |
|---|---|---|
| `GET /api/payments/booking/{bookingId}` | chủ đơn | Lấy link thanh toán + trạng thái |
| `GET /api/payments/mock-gateway/{id}` | công khai | **Cổng thanh toán giả lập** (thay VNPay sandbox) |
| `GET /api/payments/callback/return?...&signature=` | công khai | Trình duyệt quay về sau thanh toán |
| `GET /api/payments/callback/ipn?...&signature=` | công khai | IPN server-to-server, trả `RspCode` |

Thứ tự kiểm tra callback (giống VNPay IPN): **chữ ký → tồn tại → số tiền → đã xử lý chưa → cập nhật**. Mã: `00` OK, `97` sai chữ ký, `04` sai tiền, `02` đã xử lý.
Thanh toán muộn (đơn đã hết hạn): vẫn ghi nhận `SUCCEEDED` → booking quyết định giữ vé (nếu ghế còn) hoặc hoàn tiền.

### notification-service (:8185)
| Nguồn | Hành động |
|---|---|
| `booking.confirmed` | Email vé + **QR** (xem tại http://localhost:8025) |
| `booking.cancelled` | Email lý do hủy, có báo hoàn tiền |
| `ridepool.matched` | Thông báo in-app |
| `GET /api/notifications/my` | Lịch sử thông báo |

### 💰 Phí nền tảng (mô hình sàn)
| Khoản | Ai trả | Công thức | Ở đâu |
|---|---|---|---|
| Giá vé | khách → nhà xe | km × giá/km × hệ số ngày | `PricingService` |
| **Phí dịch vụ** | khách → nền tảng | max(5.000đ, 2% giá vé) mỗi ghế | `app.pricing.service-fee-*` |
| **Hoa hồng** | nhà xe → nền tảng | giá vé × `operators.commission_rate` (8%, 10%...) | trip V3, `BookingService.applyPricing` |
| Tiền trả nhà xe | nền tảng → nhà xe | giá vé − hoa hồng | `bookings.operator_payout` |

Bất biến (có test): **khách trả = tiền trả nhà xe + hoa hồng + phí dịch vụ**.
Hoàn tiền: khách **tự hủy** thì hoàn giá vé, giữ phí dịch vụ; **lỗi hệ thống** (mất ghế) thì hoàn toàn bộ (`SagaHandler.refundAmount`).

### tracking-service (:8186)
| Endpoint | Quyền | Làm gì |
|---|---|---|
| `POST /api/tracking/locations` | DRIVER / OPERATOR | App tài xế gửi GPS (bỏ qua bản tin cũ, đến sai thứ tự) |
| `GET /api/tracking/trips/{id}` | công khai | Vị trí mới nhất |
| `GET /api/tracking/trips/{id}/eta` | công khai | ETA tới các điểm dừng còn lại, số phút trễ |
| `GET /api/tracking/vehicles/nearby?lat&lng&radiusKm` | đã đăng nhập | Xe gần một điểm (Redis `GEOSEARCH`) |
| `POST /api/tracking/simulate/{tripId}?speedup=60` | đã đăng nhập | Cho xe ảo chạy để demo |

ETA = (km đường bộ còn lại) / tốc độ. Vị trí được **chiếu lên lộ trình** (`RouteProgress`) để biết đã đi bao nhiêu km; tốc độ là EMA, nếu < 20 km/h (kẹt xe) thì dùng tốc độ kế hoạch.

### realtime-service (:8187): WebSocket duy nhất
```mermaid
flowchart LR
  BK[booking] -- seat.map-changed --> K[(Kafka)]
  TR[tracking] -- tracking.location --> K
  PM[payment] -- payment.initiated --> K
  RP[ridepool] -- ridepool.* --> K
  K -- group riêng mỗi instance --> RT1[realtime #1]
  K -- group riêng mỗi instance --> RT2[realtime #2]
  RT1 -- STOMP --> U1[Trình duyệt]
  RT2 -- STOMP --> U2[Trình duyệt]
```
| Kênh STOMP | Ai nghe | Nội dung |
|---|---|---|
| `/topic/trips/{id}/seats` | công khai | Ghế đổi trạng thái (**gom 200ms**) |
| `/topic/trips/{id}/location` | công khai | Vị trí xe (**≤ 1 lần/giây**) |
| `/topic/ridepool/{poolTripId}` | công khai | Lộ trình xe ghép thay đổi |
| `/user/queue/bookings` | chủ tài khoản (JWT) | CREATED / CONFIRMED / CANCELLED |
| `/user/queue/payments` | chủ tài khoản | Link thanh toán |
| `/user/queue/ridepool` | chủ tài khoản | Kết quả ghép xe |

Scale ngang: mỗi instance có **consumer group riêng** (`realtime-${random.uuid}`), nên instance nào cũng nhận đủ sự kiện, không cần sticky session. Kênh chỉ đọc: client gửi `SEND` sẽ bị chặn.

### ridepool-service (:8188): xe ghép
| Endpoint | Quyền | Làm gì |
|---|---|---|
| `GET /api/ridepool/quote?pickupLat&pickupLng&dropoffLat&dropoffLng` | công khai | Báo giá đi riêng / đi ghép / phí nền tảng |
| `POST /api/ridepool/requests` | đã đăng nhập | Đặt xe ghép (khung giờ đón 10 phút) |
| `GET /api/ridepool/requests/my`, `/{id}`; `POST /{id}/cancel` | chủ yêu cầu | Xem, hủy (rút khỏi lộ trình, tính lại giờ đón cho người còn lại) |
| `GET /api/ridepool/trips/{id}` | công khai | Lộ trình xe ghép + ETA từng điểm |
| `POST /api/ridepool/match-now` | ADMIN / OPERATOR | Chạy ghép ngay (demo) |
| `GET /api/ridepool/simulate`, `/simulate/compare` | công khai | Mô phỏng và so sánh chiến lược |

**Thuật toán ghép (3 tầng lọc, từ rẻ đến đắt)**
```mermaid
flowchart TD
  A[Yêu cầu mới trong lô 15-30s] --> B[GridIndex: xe có điểm trong vòng 3 km]
  B --> C[CandidateFilter: cùng hướng cos >= 0.7 VÀ điểm đón cách điểm dừng <= 3 km hoặc nằm trong hành lang 2 km]
  C --> D[InsertionHeuristic: thử mọi cặp vị trí đón i, trả j]
  D --> E{Ràng buộc: sức chứa, khung giờ đón, đi vòng <= 1.4 x đi thẳng + 5 phút, thêm <= 15 phút}
  E -->|hợp lệ| F[Chi phí = số phút lộ trình dài thêm]
  F --> G[Phân công: GREEDY hoặc HUNGARIAN]
  G --> H[Khách còn lại: mở xe mới, chọn xe rảnh gần nhất KỊP giờ]
```
**Kết quả mô phỏng** (1.000 khách / 60 phút, 7 điểm nóng TP.HCM, seed 42, `GET /api/ridepool/simulate/compare`):

| Chiến lược | Số xe (không ghép: 1.000) | Giảm xe | Giảm km | Khách đi chung | Đi vòng TB | Đi vòng p95 |
|---|---|---|---|---|---|---|
| Greedy, ghép ngay | 361 | 63.9% | 47.1% | 95.0% | 16.7% | 51.1% |
| Greedy, lô 30s | 362 | 63.8% | 46.7% | 94.8% | 16.8% | 52.1% |
| Hungarian, lô 30s | 360 | 64.0% | 46.9% | 94.9% | 17.0% | 51.0% |
| Hungarian, lô 120s | **351** | **64.9%** | 46.9% | 96.2% | 18.0% | 52.6% |

Trade-off: lô dài hơn kết hợp Hungarian thì **ít xe hơn**, nhưng khách chờ quyết định lâu hơn và đi vòng nhiều hơn một chút. Mô phỏng dùng khoảng cách chim bay × 1.3 (`HaversineTravelTime`); có thể thay bằng OSRM (đường bộ thật) chỉ bằng cách đổi bean `TravelTimeModel`.

## mobile-app: một mã nguồn cho iOS, Android và Web (Expo SDK 58, React Native, TypeScript)
| Màn hình | Gọi API | Realtime (STOMP) |
|---|---|---|
| `login` | `POST /api/auth/login`, `/register` | – |
| `(tabs)/index` Tìm chuyến | `GET /api/stops`, `/api/trips/search` | – |
| `trip/[id]` Chọn ghế | `GET /api/trips/{id}`, `/quote`, `/api/bookings/trips/{id}/seats`, `POST /api/bookings` | `/topic/trips/{id}/seats` |
| `booking/[id]` Đơn vé | `GET /api/bookings/{id}`, `/api/payments/booking/{id}`, `POST /cancel` | `/user/queue/bookings`, `/user/queue/payments` |
| `track/[tripId]` Theo dõi xe | `GET /api/tracking/trips/{id}/eta`, `POST/DELETE /simulate` | `/topic/trips/{id}/location` |
| `(tabs)/ride`, `ride/[id]` Xe ghép | `/api/ridepool/quote`, `/requests`, `/trips/{id}`, `/simulate/compare` | `/user/queue/ridepool`, `/topic/ridepool/{id}` |
| `(tabs)/account` | `GET /api/users/me`, `/api/notifications/my` | – |
| `driver/*` (tab tài xế), `drive/[tripId]` (chạy chuyến: GPS, soát vé) | `/api/manage/trips`, `/api/bookings/manage/trips/{id}/*`, `POST /api/tracking/locations` | – |
| `operator/*` (tab nhà xe), `manage/*` (tuyến, xe, lịch) và `admin/*` (tab quản trị); màn hình dùng chung ở `src/screens/` | `/api/manage/*`, `/api/bookings/reports/revenue`, `POST /api/routes`, `/buses`, `/schedules`, `/stops`, `/api/users` | – |

Bản đồ dùng Leaflet + OpenStreetMap (không cần API key): trên điện thoại nằm trong `react-native-webview`, trên web nằm trong `iframe` (`LeafletMap.web.tsx`). Cập nhật vị trí xe bằng `injectJavaScript`/`postMessage` nên không tải lại bản đồ.

## Cơ sở dữ liệu: MySQL 8.4 (host :3308, trong Docker :3306)
- Mỗi service một database (`infra/mysql/init.sql`), migration bằng Flyway (`db/migration`), Hibernate `ddl-auto: validate`.
- Thời gian lưu bằng `DATETIME(6)` theo **UTC**: JDBC đặt `connectionTimeZone=UTC` và `hibernate.jdbc.time_zone=UTC`, server chạy `--default-time-zone=+00:00`.
- Các chỗ dùng tính năng riêng của MySQL:

| Nhu cầu | Cách làm | File |
|---|---|---|
| Consumer chống xử lý lặp | `INSERT IGNORE` | `common-outbox/IdempotencyGuard` |
| Nhiều instance đọc outbox không trùng | `FOR UPDATE SKIP LOCKED` | `common-outbox/OutboxRelay` |
| Khởi tạo N ghế | CTE đệ quy `WITH RECURSIVE` | `booking/domain/Repositories.initSeats` |
| Báo cáo doanh thu | `SUM(CASE WHEN ...)` | `booking/domain/Repositories.revenue` |
| Cấp id lộ trình trước khi lưu | `UPDATE pool_trip_seq SET v = LAST_INSERT_ID(v+1)` | `ridepool/service/MatchingJob` |
| Chỉ 1 instance chạy ghép xe | `SELECT ... FROM job_locks FOR UPDATE SKIP LOCKED` | `ridepool/service/MatchingJob` |
