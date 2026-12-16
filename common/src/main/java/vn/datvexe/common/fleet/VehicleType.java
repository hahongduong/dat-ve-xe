package vn.datvexe.common.fleet;

/**
 * Loai xe chay xe ghep (don tra tan noi) pho bien o mien Bac.
 * seats = so CHO KHACH (khong tinh ghe tai xe): xe "7 cho" chi cho duoc 6 khach.
 */
public enum VehicleType {
    SEDAN_4("Xe 4 chỗ (sedan)", 4),
    SUV_7("Xe 7 chỗ (SUV/MPV)", 6),
    LIMO_9("Limousine 9 chỗ", 9),
    LIMO_11("Limousine 11 chỗ", 11),
    VAN_16("Xe 16 chỗ", 15);

    public final String label;
    public final int seats;

    VehicleType(String label, int seats) { this.label = label; this.seats = seats; }

    public static VehicleType parse(String s) {
        try { return VehicleType.valueOf(s); }
        catch (Exception e) { throw new IllegalArgumentException("Loai xe khong hop le: " + s); }
    }
}
