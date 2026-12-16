-- Phi nen tang: chi tai xe chiu 2% tien moi chuyen; khach khong tra phi dich vu.
ALTER TABLE drivers MODIFY commission_rate DECIMAL(5,4) NOT NULL DEFAULT 0.0200;
UPDATE drivers SET commission_rate = 0.0200;
