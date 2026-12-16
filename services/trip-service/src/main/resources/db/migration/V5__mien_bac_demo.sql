-- Du lieu demo MIEN BAC, xoay quanh Ha Noi. Toa do gan dung tam khu vuc.
-- Tinh / thanh theo dia gioi sau sap nhap (01/07/2025); ten cu ghi trong ngoac de khach de nhan ra.
INSERT INTO areas (id, province, name, description, lat, lng) VALUES
 (1,  'Hà Nội', 'Hoàn Kiếm - Ba Đình - Tây Hồ', 'Phố cổ, Hồ Gươm, Lăng Bác, Hồ Tây', 21.0285, 105.8542),
 (2,  'Hà Nội', 'Đống Đa - Hai Bà Trưng', 'Ô Chợ Dừa, Kim Liên, Bạch Mai, Times City', 21.0128, 105.8400),
 (3,  'Hà Nội', 'Cầu Giấy - Mỹ Đình', 'Cầu Giấy, Dịch Vọng, Mỹ Đình, Bến xe Mỹ Đình', 21.0285, 105.7820),
 (4,  'Hà Nội', 'Thanh Xuân - Hà Đông', 'Ngã Tư Sở, Royal City, Văn Quán, Mỗ Lao', 20.9850, 105.7900),
 (5,  'Hà Nội', 'Hoàng Mai - Linh Đàm', 'Giáp Bát, Linh Đàm, Định Công, Bến xe Nước Ngầm', 20.9800, 105.8420),
 (6,  'Hà Nội', 'Long Biên - Gia Lâm', 'Long Biên, Bồ Đề, Vinhomes Riverside, Bến xe Gia Lâm', 21.0450, 105.8900),
 (7,  'Hà Nội', 'Bắc Từ Liêm - Nam Từ Liêm', 'Phạm Văn Đồng, Cổ Nhuế, Vinhomes Smart City', 21.0500, 105.7650),
 (8,  'Hà Nội', 'Sân bay Nội Bài', 'Nhà ga T1, T2', 21.2187, 105.8042),
 (9,  'Hà Nội', 'Đông Anh - Sóc Sơn', 'Đông Anh, Kim Chung, Sóc Sơn', 21.1400, 105.8500),
 (10, 'Hà Nội', 'Thường Tín - Phú Xuyên', 'Thường Tín, Phú Xuyên (dọc cao tốc Pháp Vân)', 20.8700, 105.8600),
 (11, 'Hải Phòng', 'Trung tâm Hải Phòng', 'Lê Chân, Ngô Quyền, Hồng Bàng', 20.8449, 106.6881),
 (12, 'Hải Phòng', 'Kiến An - Dương Kinh', 'Kiến An, Dương Kinh, An Lão', 20.8100, 106.6300),
 (13, 'Hải Phòng', 'Thủy Nguyên', 'Thủy Nguyên, VSIP Hải Phòng', 20.9300, 106.6700),
 (14, 'Hải Phòng', 'Đồ Sơn', 'Bãi biển Đồ Sơn', 20.7100, 106.7800),
 (15, 'Hải Phòng', 'TP. Hải Dương (cũ)', 'Trung tâm Hải Dương cũ, Cẩm Giàng', 20.9373, 106.3146),
 (16, 'Quảng Ninh', 'Bãi Cháy - Hạ Long', 'Bãi Cháy, Tuần Châu, Sun World', 20.9500, 107.0500),
 (17, 'Quảng Ninh', 'Hòn Gai - Hạ Long', 'Hòn Gai, Hồng Hải, Cao Xanh', 20.9550, 107.0800),
 (18, 'Quảng Ninh', 'Cẩm Phả', 'Cẩm Phả, Cửa Ông', 21.0100, 107.2900),
 (19, 'Quảng Ninh', 'Uông Bí - Đông Triều', 'Uông Bí, Đông Triều, Yên Tử', 21.0350, 106.7700),
 (20, 'Ninh Bình', 'TP. Nam Định (cũ)', 'Trung tâm Nam Định cũ, Mỹ Lộc', 20.4200, 106.1700),
 (21, 'Ninh Bình', 'Hải Hậu - Giao Thủy (Nam Định cũ)', 'Hải Hậu, Giao Thủy, Xuân Trường', 20.1800, 106.2900),
 (22, 'Ninh Bình', 'TP. Ninh Bình - Hoa Lư', 'Trung tâm Ninh Bình, Hoa Lư', 20.2500, 105.9750),
 (23, 'Ninh Bình', 'Phủ Lý (Hà Nam cũ)', 'Phủ Lý, Duy Tiên, Kim Bảng', 20.5400, 105.9130),
 (24, 'Ninh Bình', 'Tràng An - Tam Cốc', 'Khu du lịch Tràng An, Tam Cốc, Bái Đính', 20.2160, 105.9300),
 (25, 'Hưng Yên', 'TP. Thái Bình (cũ)', 'Trung tâm Thái Bình cũ, Vũ Thư', 20.4500, 106.3400),
 (26, 'Hưng Yên', 'Phố Hiến - Hưng Yên', 'Trung tâm Hưng Yên cũ, Kim Động', 20.6460, 106.0510),
 (27, 'Hưng Yên', 'Văn Giang - Ecopark', 'Ecopark, Văn Giang, Văn Lâm', 20.9400, 105.9500),
 (28, 'Bắc Ninh', 'TP. Bắc Ninh - Từ Sơn', 'Trung tâm Bắc Ninh cũ, Từ Sơn, KCN VSIP', 21.1860, 106.0760),
 (29, 'Bắc Ninh', 'TP. Bắc Giang (cũ)', 'Trung tâm Bắc Giang cũ, KCN Đình Trám, Quang Châu', 21.2730, 106.1940),
 (30, 'Thái Nguyên', 'TP. Thái Nguyên', 'Trung tâm, ĐH Thái Nguyên', 21.5940, 105.8480),
 (31, 'Thái Nguyên', 'Sông Công - Phổ Yên', 'KCN Yên Bình, Samsung Phổ Yên', 21.4700, 105.8500),
 (32, 'Phú Thọ', 'Vĩnh Yên (Vĩnh Phúc cũ)', 'Vĩnh Yên, Tam Đảo, Phúc Yên', 21.3100, 105.6000),
 (33, 'Phú Thọ', 'Việt Trì', 'Trung tâm Việt Trì, Đền Hùng', 21.3220, 105.4020),
 (34, 'Phú Thọ', 'TP. Hòa Bình (cũ)', 'Trung tâm Hòa Bình cũ, Mai Châu', 20.8170, 105.3380),
 (35, 'Lạng Sơn', 'TP. Lạng Sơn', 'Trung tâm Lạng Sơn, Đồng Đăng', 21.8530, 106.7610),
 (36, 'Lào Cai', 'Sa Pa', 'Thị xã Sa Pa cũ', 22.3360, 103.8440),
 (37, 'Lào Cai', 'TP. Lào Cai', 'Trung tâm Lào Cai, cửa khẩu Kim Thành', 22.4860, 103.9700);
ALTER TABLE areas AUTO_INCREMENT = 100;

-- Tai xe demo (user_id khop voi user-service: taixe@ = 3, taixe2@ = 6, taixe3@ = 7, taixemoi@ = 8)
INSERT INTO drivers (id, user_id, full_name, phone, license_class, license_number, license_expiry, status) VALUES
 (100, 3, 'Nguyễn Văn Hùng', '0912345601', 'D1', '010123456789', '2029-06-30', 'ACTIVE'),
 (101, 6, 'Trần Minh Tuấn',  '0912345602', 'B',  '010223456789', '2034-03-15', 'ACTIVE'),
 (102, 7, 'Lê Quang Huy',    '0912345603', 'B2_OLD', '360123456789', '2027-11-20', 'ACTIVE'),
 (103, 8, 'Phạm Đức Anh',    '0912345604', 'D1', '220123456789', '2030-01-10', 'PENDING');

INSERT INTO vehicles (id, driver_id, plate, type, seat_count, brand_model, color, manufacture_year, registration_expiry, insurance_expiry, amenities) VALUES
 (1, 100, '30E-123.45', 'LIMO_9', 9, 'Ford Transit Limousine', 'Đen', 2023, '2027-05-30', '2027-05-30', 'wifi,nuoc,sac,dieu_hoa,cop_rong'),
 (2, 100, '30H-456.78', 'SUV_7',  6, 'Toyota Innova Cross',    'Trắng', 2024, '2027-08-01', '2027-08-01', 'nuoc,sac,dieu_hoa'),
 (3, 101, '30K-246.80', 'SUV_7',  6, 'Mitsubishi Xpander',     'Bạc', 2022, '2027-02-10', '2027-02-10', 'nuoc,sac,dieu_hoa'),
 (4, 102, '30A-888.99', 'SEDAN_4', 4, 'Toyota Vios',           'Trắng', 2021, '2027-01-15', '2027-01-15', 'nuoc,dieu_hoa'),
 (5, 103, '30F-111.22', 'LIMO_9', 9, 'Hyundai Solati Limousine','Xám', 2024, '2028-01-01', '2028-01-01', 'wifi,nuoc,sac,dieu_hoa,cop_rong');
ALTER TABLE vehicles AUTO_INCREMENT = 100;

-- Tuyen quen chay (moi chieu 1 tuyen)
INSERT INTO routes (id, driver_id, origin_province, destination_province, distance_km, duration_minutes, seat_price, whole_car_price) VALUES
 (1, 100, 'Hà Nội', 'Ninh Bình', 95, 120, 150000, 1200000),   -- Ha Noi -> Nam Dinh / Ninh Binh
 (2, 100, 'Ninh Bình', 'Hà Nội', 95, 120, 150000, 1200000),
 (3, 101, 'Hà Nội', 'Hải Phòng', 120, 130, 180000, 950000),
 (4, 101, 'Hải Phòng', 'Hà Nội', 120, 130, 180000, 950000),
 (5, 102, 'Hà Nội', 'Bắc Ninh', 35, 60, 90000, 300000),
 (6, 102, 'Bắc Ninh', 'Hà Nội', 35, 60, 90000, 300000),
 (7, 100, 'Hà Nội', 'Quảng Ninh', 160, 150, 250000, 2000000),
 (8, 100, 'Quảng Ninh', 'Hà Nội', 160, 150, 250000, 2000000);
ALTER TABLE routes AUTO_INCREMENT = 100;

-- Khu vuc don (dau Ha Noi) / tra cho tung tuyen. San bay Noi Bai phu thu 100.000d.
INSERT INTO route_areas (route_id, area_id, side, surcharge) VALUES
 (1,1,'PICKUP',0),(1,2,'PICKUP',0),(1,3,'PICKUP',0),(1,4,'PICKUP',0),(1,5,'PICKUP',0),(1,10,'PICKUP',0),(1,8,'PICKUP',150000),
 (1,23,'DROPOFF',0),(1,20,'DROPOFF',0),(1,21,'DROPOFF',30000),(1,22,'DROPOFF',0),(1,24,'DROPOFF',20000),
 (2,20,'PICKUP',0),(2,21,'PICKUP',30000),(2,22,'PICKUP',0),(2,23,'PICKUP',0),(2,24,'PICKUP',20000),
 (2,1,'DROPOFF',0),(2,2,'DROPOFF',0),(2,3,'DROPOFF',0),(2,4,'DROPOFF',0),(2,5,'DROPOFF',0),(2,8,'DROPOFF',150000),
 (3,1,'PICKUP',0),(3,2,'PICKUP',0),(3,5,'PICKUP',0),(3,6,'PICKUP',0),(3,8,'PICKUP',100000),
 (3,15,'DROPOFF',0),(3,11,'DROPOFF',0),(3,12,'DROPOFF',0),(3,13,'DROPOFF',0),(3,14,'DROPOFF',30000),
 (4,11,'PICKUP',0),(4,12,'PICKUP',0),(4,13,'PICKUP',0),(4,14,'PICKUP',30000),(4,15,'PICKUP',0),
 (4,1,'DROPOFF',0),(4,2,'DROPOFF',0),(4,5,'DROPOFF',0),(4,6,'DROPOFF',0),(4,8,'DROPOFF',100000),
 (5,1,'PICKUP',0),(5,2,'PICKUP',0),(5,3,'PICKUP',0),(5,6,'PICKUP',0),(5,7,'PICKUP',0),(5,9,'PICKUP',0),
 (5,28,'DROPOFF',0),(5,29,'DROPOFF',40000),
 (6,28,'PICKUP',0),(6,29,'PICKUP',40000),
 (6,1,'DROPOFF',0),(6,2,'DROPOFF',0),(6,3,'DROPOFF',0),(6,6,'DROPOFF',0),(6,7,'DROPOFF',0),(6,9,'DROPOFF',0),
 (7,1,'PICKUP',0),(7,2,'PICKUP',0),(7,3,'PICKUP',0),(7,6,'PICKUP',0),(7,8,'PICKUP',150000),
 (7,19,'DROPOFF',0),(7,16,'DROPOFF',0),(7,17,'DROPOFF',0),(7,18,'DROPOFF',50000),
 (8,16,'PICKUP',0),(8,17,'PICKUP',0),(8,18,'PICKUP',50000),(8,19,'PICKUP',0),
 (8,1,'DROPOFF',0),(8,2,'DROPOFF',0),(8,3,'DROPOFF',0),(8,6,'DROPOFF',0),(8,8,'DROPOFF',150000);

-- Ke hoach chay lap lai (days_of_week: 127 hang ngay, 31 = T2-T6, 112 = T6-CN)
INSERT INTO schedules (driver_id, route_id, vehicle_id, departure_time, days_of_week) VALUES
 (100, 1, 1, '06:00', 127), (100, 2, 1, '09:30', 127), (100, 1, 1, '13:30', 127), (100, 2, 1, '17:00', 127),
 (101, 3, 3, '06:30', 127), (101, 4, 3, '10:30', 127), (101, 3, 3, '14:30', 127), (101, 4, 3, '18:30', 127),
 (102, 5, 4, '07:00', 31),  (102, 6, 4, '17:30', 31);
