-- Tai xe soat ve: thoi diem khach len xe (null = chua len).
ALTER TABLE bookings ADD COLUMN boarded_at DATETIME(6) NULL;
