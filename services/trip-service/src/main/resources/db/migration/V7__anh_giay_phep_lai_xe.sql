-- Anh giay to cua tai xe (hien tai: 2 mat GPLX). Quan tri vien doi chieu truoc khi duyet.
CREATE TABLE driver_documents (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    driver_id    BIGINT       NOT NULL,
    doc_type     VARCHAR(30)  NOT NULL,           -- LICENSE_FRONT, LICENSE_BACK
    content_type VARCHAR(30)  NOT NULL,           -- image/jpeg, image/png
    size_bytes   INT          NOT NULL,
    data         MEDIUMBLOB   NOT NULL,
    uploaded_at  DATETIME(6)  NOT NULL,
    UNIQUE (driver_id, doc_type),
    FOREIGN KEY (driver_id) REFERENCES drivers(id)
);
