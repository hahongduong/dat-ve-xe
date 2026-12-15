-- Hoa hong nen tang thu tu nha xe (ty le tren gia ve). Moi nha xe thuong luong 1 muc rieng.
ALTER TABLE operators ADD COLUMN commission_rate DECIMAL(5,4) NOT NULL DEFAULT 0.0800
    CHECK (commission_rate >= 0 AND commission_rate < 0.5);
UPDATE operators SET commission_rate = 0.1000 WHERE id = 2;
