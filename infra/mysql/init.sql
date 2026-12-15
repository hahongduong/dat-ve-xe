-- Moi service mot database rieng (database-per-service). Khong service nao doc DB cua service khac.
CREATE DATABASE user_db;
CREATE DATABASE trip_db;
CREATE DATABASE booking_db;
CREATE DATABASE payment_db;
CREATE DATABASE notification_db;
CREATE DATABASE ridepool_db;

-- Tai khoan ung dung chi co quyen tren cac DB cua he thong
GRANT ALL PRIVILEGES ON user_db.*         TO 'datvexe'@'%';
GRANT ALL PRIVILEGES ON trip_db.*         TO 'datvexe'@'%';
GRANT ALL PRIVILEGES ON booking_db.*      TO 'datvexe'@'%';
GRANT ALL PRIVILEGES ON payment_db.*      TO 'datvexe'@'%';
GRANT ALL PRIVILEGES ON notification_db.* TO 'datvexe'@'%';
GRANT ALL PRIVILEGES ON ridepool_db.*     TO 'datvexe'@'%';
FLUSH PRIVILEGES;
