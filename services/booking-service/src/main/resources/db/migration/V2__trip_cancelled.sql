-- Nha xe huy chuyen (su kien trip.cancelled): danh dau de chan dat moi va xu ly thanh toan den muon.
ALTER TABLE trip_inventory ADD COLUMN cancelled BOOLEAN NOT NULL DEFAULT FALSE;
