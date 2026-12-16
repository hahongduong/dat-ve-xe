package vn.datvexe.trip.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.trip.domain.Model.Driver;
import vn.datvexe.trip.domain.Model.DriverDocument;
import vn.datvexe.trip.domain.Repositories.DriverDocumentRepo;

import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Anh GPLX cua tai xe: tai len khi dang ky (hoac bo sung khi cho duyet), quan tri vien xem de doi chieu. */
@Service
@RequiredArgsConstructor
public class DocumentService {
    /** Loai giay to bat buoc -> ten hien thi. */
    public static final Map<String, String> TYPES = new LinkedHashMap<>();
    static {
        TYPES.put("LICENSE_FRONT", "GPLX mặt trước");
        TYPES.put("LICENSE_BACK", "GPLX mặt sau");
    }
    static final int MAX_BYTES = 3 * 1024 * 1024;

    public record DocumentView(String type, String label, String contentType, int sizeBytes, Instant uploadedAt, String dataUrl) {}

    private final DriverDocumentRepo docs;

    @Transactional
    public DocumentView upload(Driver d, String type, String contentType, String base64) {
        if (!TYPES.containsKey(type)) throw ApiException.badRequest("INVALID_DOC_TYPE", "Loại giấy tờ không hợp lệ");
        if (Driver.LOCKED.equals(d.getStatus())) throw ApiException.forbidden("Tài khoản đã bị khóa");
        byte[] bytes;
        try {
            String b64 = base64.contains(",") ? base64.substring(base64.indexOf(',') + 1) : base64;
            bytes = Base64.getDecoder().decode(b64.replaceAll("\\s", ""));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("INVALID_IMAGE", "Ảnh không hợp lệ");
        }
        if (bytes.length > MAX_BYTES) throw ApiException.badRequest("IMAGE_TOO_LARGE", "Ảnh tối đa 3 MB");
        if (bytes.length < 10 * 1024) throw ApiException.badRequest("IMAGE_TOO_SMALL", "Ảnh quá nhỏ, chụp rõ nét toàn bộ giấy phép lái xe");
        String real = sniff(bytes);
        if (real == null) throw ApiException.badRequest("INVALID_IMAGE", "Chỉ nhận ảnh JPG hoặc PNG");
        DriverDocument doc = docs.findByDriverIdAndDocType(d.getId(), type).orElseGet(DriverDocument::new);
        doc.setDriverId(d.getId());
        doc.setDocType(type);
        doc.setContentType(real);
        doc.setSizeBytes(bytes.length);
        doc.setData(bytes);
        doc.setUploadedAt(Instant.now());
        docs.save(doc);
        return view(doc, true);
    }

    @Transactional(readOnly = true)
    public List<DocumentView> list(long driverId, boolean withData) {
        return docs.findByDriverIdOrderByDocTypeDesc(driverId).stream().map(x -> view(x, withData)).toList();
    }

    /** Quan tri vien chi duyet duoc khi tai xe da tai du anh 2 mat GPLX. */
    public void requireLicensePhotos(long driverId) {
        if (docs.countByDriverIdAndDocTypeIn(driverId, TYPES.keySet()) < TYPES.size()) {
            throw ApiException.badRequest("MISSING_LICENSE_PHOTOS", "Tài xế chưa tải đủ ảnh 2 mặt giấy phép lái xe, chưa thể duyệt");
        }
    }

    static String sniff(byte[] b) {
        if (b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "image/jpeg";
        if (b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "image/png";
        return null;
    }

    private static DocumentView view(DriverDocument d, boolean withData) {
        return new DocumentView(d.getDocType(), TYPES.getOrDefault(d.getDocType(), d.getDocType()), d.getContentType(), d.getSizeBytes(),
                d.getUploadedAt(), withData ? "data:" + d.getContentType() + ";base64," + Base64.getEncoder().encodeToString(d.getData()) : null);
    }
}
