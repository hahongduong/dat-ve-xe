# Khảo sát thị trường: xe ghép / xe tiện chuyến miền Bắc

Tài liệu ghi lại những gì đã khảo sát và các quyết định thiết kế rút ra từ đó.

## 1. Thị trường đang vận hành thế nào

| Quan sát | Nguồn | Áp dụng vào app |
|---|---|---|
| Các nền tảng đặt vé (Vexere, MoMo vé xe) tìm theo **nơi đi, nơi đến, ngày đi, số khách**, rồi hiện **danh sách chuyến để khách tự chọn**: giờ, loại xe, giá, số chỗ còn | [vietnamtourism.com](https://www.vietnamtourism.com/vi/xe-khach-vexere-viet-nam-cam-nang-toan-tap-ve-at-ve-va-di-ch), [momo.vn](https://www.momo.vn/ve-xe/xe-nam-dinh-limousine) | Trang tìm chuyến có ô Đón / Trả riêng, chọn từ lịch, giờ, số người. Kết quả là danh sách có lọc và sắp xếp. **Không ghép tự động.** |
| Xe limousine / xe ghép Hà Nội đi các tỉnh lân cận **đón trả tận nhà** trong nội thành, có phụ thu khi đón xa (ví dụ sân bay) | [mia.vn](https://mia.vn/cam-nang-du-lich/xe-limousine-nam-dinh-ha-noi-12426), [greensm.com](https://www.greensm.com/vn-vi/news/nha-xe-binh-an) | Đón và trả theo **khu vực** (Mỹ Đình, Cầu Giấy, Nội Bài...) kèm **địa chỉ cụ thể**. Tài xế đặt **phụ thu** riêng cho từng khu vực. |
| Giá vé Hà Nội đi Nam Định / Ninh Bình (khoảng 90–100 km) bằng limousine 9 chỗ vào khoảng 110–150 nghìn đồng mỗi ghế | [momo.vn](https://www.momo.vn/ve-xe/xe-nam-dinh-limousine), [mia.vn](https://mia.vn/cam-nang-du-lich/xe-limousine-nam-dinh-ha-noi-12426) | Dữ liệu mẫu: Hà Nội – Ninh Bình 150k/ghế; giá gợi ý cho chuyến theo yêu cầu khoảng 1.600đ/km/người. |
| Khách hay **bao cả xe** cho gia đình hoặc đi sân bay | (như trên) | Có chế độ **Bao xe**: giá riêng, lấy hết ghế. |
| Nhiều khách trả **tiền mặt cho tài xế** | (thực tế các nhà xe nhỏ) | Hai cách trả: **Tiền mặt** (xác nhận ngay) hoặc **Online** (giữ chỗ 10 phút). Kèm đối soát tiền mặt và phí sàn. |

## 2. Pháp lý: hạng giấy phép lái xe (từ 1/1/2025)

Theo Luật Trật tự, an toàn giao thông đường bộ 2024 và Thông tư 35/2024 ([thuviennhadat.vn](https://thuviennhadat.vn/phap-luat/tong-hop-cac-hang-bang-lai-xe-o-to-2025-645618.html), [hcc.nghean.gov.vn](https://hcc.nghean.gov.vn/tin-tong-hop/quy-trinh-sat-hach-lai-xe-o-to-cac-hang-b-c1-c-d1-d2-va-d-tu-1-1-2025-1841.html)):

| Hạng | Chở tối đa (không kể tài xế) | Xe trong app |
|---|---|---|
| B | 8 | Sedan 4 chỗ, SUV 7 chỗ |
| D1 | 16 | Limousine 9 / 11 chỗ, Ford Transit 16 chỗ |
| D2 | 29 | |
| D | trên 29 | |
| B2, C, D, E (mẫu cũ, còn hạn) | quy đổi tương ứng | được chấp nhận |
| B1 | không được kinh doanh vận tải | bị từ chối |

Hệ thống kiểm tra lại ở **mọi** bước sau: khi đăng ký tài xế, khi thêm xe, khi xác nhận chạy và khi nhận chuyến theo yêu cầu. Các điều kiện là: còn hạn, đúng hạng so với số chỗ của xe, xe còn hạn đăng kiểm và bảo hiểm. Quản trị viên đối chiếu bản gốc giấy tờ rồi mới duyệt.

## 3. Quyết định thiết kế

1. **Chỉ có tài xế, không có nhà xe.** Xe ghép phần lớn là tài xế tự chạy. Mỗi tài xế tự quản lý xe, tuyến, lịch và ngày nghỉ của mình.
2. **Chuyến chỉ hiện ra khi tài xế bấm "Xác nhận chạy".** Kế hoạch lặp lại tự sinh chuyến *dự kiến* trong 14 ngày tới, nhưng khách không thấy các chuyến này. Tài xế chỉ được xác nhận trong vòng 3 ngày trước giờ chạy, nên khách không gặp "chuyến ảo" tài xế chưa chắc chạy.
3. **Lịch nghỉ.** Tài xế nghỉ thì mọi xe nghỉ; cũng có thể cho riêng một xe nghỉ (bảo dưỡng, đăng kiểm). Chuyến dự kiến trong ngày nghỉ bị bỏ, chuyến đã mở bán bị hủy và khách được hoàn tiền.
4. **Xe theo yêu cầu (chuyến lẻ).** Khách đăng giờ, điểm đón và điểm trả, số người, giá đề xuất (có giá gợi ý). Tài xế tự chọn nhận. Không ghép tự động. Hai tài xế bấm nhận cùng lúc thì chỉ một người được (optimistic lock).
5. **Chống đặt chỗ ảo và spam:**
   - Gateway giới hạn tốc độ **theo IP** (token bucket trên Redis) cho đặt chỗ, đăng ký, đăng nhập và đăng yêu cầu xe.
   - Gateway gắn header `X-Client-Ip` do chính nó xác định; giá trị client tự gửi lên bị xóa.
   - booking-service giới hạn:
     - tối đa 8 đơn mỗi giờ từ một IP
     - tối đa 3 chuyến chưa đi trên một tài khoản
     - một đơn trên một chuyến
     - hủy 4 lần trong 7 ngày thì tạm khóa đặt chỗ
     - 2 lần "không đến" trong 60 ngày thì không được trả tiền mặt nữa
   - Yêu cầu xe: tối đa 2 yêu cầu đang mở trên một tài khoản, 6 yêu cầu mỗi giờ từ một IP. Hủy sau khi tài xế đã nhận 3 lần trong 7 ngày thì bị tạm khóa.
   - Đăng nhập sai 5 lần thì khóa 15 phút. Tối đa 5 tài khoản được tạo mỗi ngày từ một IP.
6. **Phí nền tảng chỉ tài xế chịu: 2% tiền mỗi chuyến.** Khách trả đúng giá tài xế đặt, không có phí dịch vụ. Khách trả online thì sàn chuyển lại cho tài xế sau khi trừ 2%; khách trả tiền mặt thì tài xế nộp 2% cho sàn khi đối soát.
7. **Bắt đầu với miền Bắc.** Gồm 10 tỉnh / thành quanh Hà Nội, dùng tên sau sáp nhập 07/2025, với 37 khu vực đón và trả.
