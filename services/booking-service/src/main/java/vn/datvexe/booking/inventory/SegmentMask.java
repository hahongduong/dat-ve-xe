package vn.datvexe.booking.inventory;

/**
 * Bitmask chang. Tuyen co n diem dung (0..n-1) -> n-1 chang; chang k = diem k -> diem k+1.
 * Ve tu diem a toi diem b chiem cac chang a..b-1  =>  mask = bit a..b-1 bat.
 *
 * Vi du SG(0) - Dau Giay(1) - Bao Loc(2) - Duc Trong(3) - Da Lat(4):
 *   SG -> Bao Loc        = chang 0,1   = 0b0011
 *   Bao Loc -> Da Lat    = chang 2,3   = 0b1100   -> KHONG giao nhau => cung 1 ghe ban duoc cho 2 khach
 *   Dau Giay -> Duc Trong = chang 1,2  = 0b0110   -> giao voi ca 2 ve tren
 * Kiem tra trong: (occupied & mask) == 0. Gioi han 31 chang de an toan voi thu vien bit 32-bit cua Redis Lua.
 */
public final class SegmentMask {
    public static final int MAX_SEGMENTS = 31;

    private SegmentMask() {}

    public static long of(int fromStop, int toStop) {
        if (fromStop < 0 || toStop <= fromStop || toStop > MAX_SEGMENTS) {
            throw new IllegalArgumentException("Chang khong hop le: " + fromStop + " -> " + toStop);
        }
        return ((1L << (toStop - fromStop)) - 1) << fromStop;
    }

    public static boolean overlaps(long a, long b) { return (a & b) != 0; }

    public static boolean isFree(long occupied, long mask) { return (occupied & mask) == 0; }
}
