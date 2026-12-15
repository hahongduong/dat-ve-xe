-- Du lieu demo (ten nha xe gia dinh). Toa do lay gan dung tu ban do.
INSERT INTO operators (id, name, hotline) VALUES
 (1, 'Nha xe Demo Mien Nam', '19000001'),
 (2, 'Nha xe Demo Cao Nguyen', '19000002');

INSERT INTO stops (id, name, province, address, lat, lng) VALUES
 (1, 'Ben xe Mien Dong moi', 'TP.HCM',    'TP. Thu Duc',          10.8786, 106.8166),
 (2, 'Nga ba Dau Giay',      'Dong Nai',  'Thong Nhat, Dong Nai', 10.9372, 107.1403),
 (3, 'TP. Bao Loc',          'Lam Dong',  'Bao Loc',              11.5480, 107.8075),
 (4, 'Duc Trong',            'Lam Dong',  'Lien Nghia',           11.7350, 108.3730),
 (5, 'Ben xe Lien tinh Da Lat','Lam Dong','Phuong 3, Da Lat',     11.9275, 108.4452),
 (6, 'Ben xe Mien Tay',      'TP.HCM',    'Binh Tan',             10.7406, 106.6190),
 (7, 'TP. My Tho',           'Tien Giang','My Tho',               10.3600, 106.3600),
 (8, 'TP. Can Tho',          'Can Tho',   'Ben xe Can Tho',       10.0125, 105.7600),
 (9, 'TP. Vung Tau',         'Ba Ria - Vung Tau', 'Ben xe Vung Tau', 10.3460, 107.0843);
ALTER TABLE operators AUTO_INCREMENT = 10;
ALTER TABLE stops AUTO_INCREMENT = 100;

INSERT INTO routes (id, operator_id, code, name, price_per_km) VALUES
 (1, 1, 'SG-DL', 'Sai Gon - Da Lat',  950),
 (2, 1, 'SG-CT', 'Sai Gon - Can Tho', 1000),
 (3, 2, 'SG-VT', 'Sai Gon - Vung Tau',1300);
ALTER TABLE routes AUTO_INCREMENT = 100;

INSERT INTO route_stops (route_id, stop_order, stop_id, minutes_from_start, km_from_start) VALUES
 (1,0,1,0,0), (1,1,2,75,55), (1,2,3,240,185), (1,3,4,345,275), (1,4,5,390,305),
 (2,0,6,0,0), (2,1,7,90,70), (2,2,8,210,165),
 (3,0,1,0,0), (3,1,9,150,110);

INSERT INTO buses (id, operator_id, plate, type, seat_count) VALUES
 (1, 1, '51B-000.01', 'SLEEPER_34', 34),
 (2, 1, '51B-000.02', 'LIMOUSINE_22', 22),
 (3, 1, '51B-000.03', 'SLEEPER_34', 34),
 (4, 2, '72B-000.01', 'SEAT_29', 29);
ALTER TABLE buses AUTO_INCREMENT = 100;

INSERT INTO schedules (route_id, bus_id, departure_time) VALUES
 (1, 1, '07:00'), (1, 2, '13:00'), (1, 3, '22:00'),
 (2, 2, '06:30'),
 (3, 4, '08:00');
