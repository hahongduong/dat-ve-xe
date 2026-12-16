package vn.datvexe.common.fleet;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Hang giay phep lai xe (GPLX) duoc phep cho xe cho nguoi bao nhieu khach (khong ke tai xe).
 *
 * Theo Luat Trat tu, an toan giao thong duong bo 2024 (hieu luc 01/01/2025):
 *   B: o to cho nguoi den 8 cho (khong ke lai xe) | D1: tren 8 den 16 cho | D2: tren 16 den 29 cho | D: tren 29 cho.
 *   C1, C (va cac hang keo ro mooc E) duoc lai ca xe cua hang B.
 * GPLX cap truoc 2025 van duoc dung theo pham vi cu:
 *   B2, C: xe den 9 cho ke ca lai xe (8 khach) | D: 10-30 cho ke ca lai xe (29 khach) | E: tren 30 cho.
 *   B1 khong duoc hanh nghe lai xe kinh doanh van tai -> khong chay xe ghep.
 */
public final class LicenseRules {
    private LicenseRules() {}

    /** Ma hang -> so khach toi da (khong ke lai xe). Thu tu = thu tu hien tren man hinh dang ky. */
    public static final Map<String, Integer> MAX_PASSENGERS = new LinkedHashMap<>();
    public static final Map<String, String> LABEL = new LinkedHashMap<>();

    static {
        put("B", 8, "B (mới, từ 2025)");
        put("C1", 8, "C1");
        put("C", 8, "C");
        put("D1", 16, "D1 (đến 16 khách)");
        put("D2", 29, "D2 (đến 29 khách)");
        put("D", 999, "D (trên 29 khách)");
        put("B2_OLD", 8, "B2 (cấp trước 2025)");
        put("C_OLD", 8, "C (cấp trước 2025)");
        put("D_OLD", 29, "D (cấp trước 2025)");
        put("E_OLD", 999, "E (cấp trước 2025)");
    }

    private static void put(String code, int max, String label) { MAX_PASSENGERS.put(code, max); LABEL.put(code, label); }

    public static boolean isKnown(String licenseClass) { return licenseClass != null && MAX_PASSENGERS.containsKey(licenseClass); }

    /** Hang GPLX toi thieu (theo luat moi) cho xe cho `passengerSeats` khach. */
    public static String requiredClass(int passengerSeats) {
        if (passengerSeats <= 8) return "B";
        if (passengerSeats <= 16) return "D1";
        if (passengerSeats <= 29) return "D2";
        return "D";
    }

    public static boolean canDrive(String licenseClass, int passengerSeats) {
        Integer max = licenseClass == null ? null : MAX_PASSENGERS.get(licenseClass);
        return max != null && passengerSeats <= max;
    }

    /**
     * Kiem tra tai xe duoc lai xe nay vao ngay `onDate`.
     * @return null neu hop le, nguoc lai ly do (tieng Viet, hien thang cho nguoi dung).
     */
    public static String check(String licenseClass, LocalDate licenseExpiry, int passengerSeats, LocalDate onDate) {
        if (!isKnown(licenseClass)) return "Hạng GPLX không hợp lệ hoặc không được hành nghề lái xe kinh doanh vận tải";
        if (licenseExpiry != null && licenseExpiry.isBefore(onDate)) return "GPLX đã hết hạn ngày " + licenseExpiry;
        if (!canDrive(licenseClass, passengerSeats)) {
            return "GPLX hạng " + LABEL.get(licenseClass) + " không được lái xe " + passengerSeats
                    + " khách (cần tối thiểu hạng " + requiredClass(passengerSeats) + ")";
        }
        return null;
    }
}
