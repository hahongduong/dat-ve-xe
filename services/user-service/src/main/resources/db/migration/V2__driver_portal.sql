-- Mo hinh xe ghep: chi con KHACH HANG, TAI XE, QUAN TRI. Bo vai tro nha xe.
-- users.operator_id: voi tai xe = id ho so tai xe ben trip-service (claim operatorId trong JWT).
ALTER TABLE users
    ADD COLUMN status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',  -- ACTIVE, PENDING (tai xe cho duyet GPLX), REJECTED, LOCKED
    ADD COLUMN status_note     VARCHAR(255),
    ADD COLUMN failed_logins   INT NOT NULL DEFAULT 0,                 -- chong do mat khau
    ADD COLUMN locked_until    DATETIME(6),
    ADD COLUMN last_login_at   DATETIME(6),
    ADD COLUMN register_ip     VARCHAR(64);
CREATE INDEX idx_users_phone ON users (phone);
CREATE INDEX idx_users_role_status ON users (role, status);

DELETE FROM users WHERE role = 'OPERATOR';

-- Tai khoan demo (mat khau chung Demo@1234). INSERT IGNORE: DB da co tai khoan cung email thi bo qua.
SET @pw = '$2a$10$OkAWJr4Oh54fLiGa1o.K6.pKeQCp0S2SD3bha4mh4uPbzTAvSIiR2';
INSERT IGNORE INTO users (id, email, password_hash, full_name, phone, role, operator_id, status) VALUES
 (1, 'admin@datvexe.vn',     @pw, 'Quản trị viên',     NULL,         'ADMIN',    NULL, 'ACTIVE'),
 (3, 'taixe@datvexe.vn',     @pw, 'Nguyễn Văn Hùng',   '0912345601', 'DRIVER',   100,  'ACTIVE'),
 (4, 'khach@datvexe.vn',     @pw, 'Nguyễn Thị Lan',    '0900000002', 'CUSTOMER', NULL, 'ACTIVE'),
 (5, 'khach2@datvexe.vn',    @pw, 'Trần Văn Nam',      '0900000003', 'CUSTOMER', NULL, 'ACTIVE'),
 (6, 'taixe2@datvexe.vn',    @pw, 'Trần Minh Tuấn',    '0912345602', 'DRIVER',   101,  'ACTIVE'),
 (7, 'taixe3@datvexe.vn',    @pw, 'Lê Quang Huy',      '0912345603', 'DRIVER',   102,  'ACTIVE'),
 (8, 'taixemoi@datvexe.vn',  @pw, 'Phạm Đức Anh',      '0912345604', 'DRIVER',   103,  'PENDING');
-- DB cu: tai khoan taixe@ / khach da co -> cap nhat cho khop ho so tai xe moi
UPDATE users SET full_name = 'Nguyễn Văn Hùng', phone = '0912345601', operator_id = 100 WHERE email = 'taixe@datvexe.vn';
UPDATE users SET full_name = 'Nguyễn Thị Lan' WHERE email = 'khach@datvexe.vn';
UPDATE users SET full_name = 'Trần Văn Nam' WHERE email = 'khach2@datvexe.vn';
ALTER TABLE users AUTO_INCREMENT = 100;
