package vn.datvexe.ridepool.matching;

/**
 * Tham so dinh nghia the nao la "ghep duoc":
 *
 * @param pickupRadiusKm      diem don moi cach mot diem dung san co toi da bao xa (2-3 km)
 * @param corridorKm          hoac nam trong "hanh lang" rong bao nhieu km quanh duong di (tien duong)
 * @param minDirectionCosine  cung huong: cosine giua vector (don->tra) cua khach va cua xe, >= 0.7 ~ lech <= 45 do
 * @param maxDetourFactor     moi khach di toi da (1 + alpha) x thoi gian di thang ...
 * @param detourSlackMinutes  ... cong them vai phut dem (chuyen ngan 5 phut ma chi cho 30% = 1.5 phut la qua chat)
 * @param maxAddedMinutes     chen 1 khach moi lam lo trinh dai them toi da bao nhieu phut
 * @param vehicleCapacity     so ghe cho khach
 */
public record MatchingConfig(double pickupRadiusKm, double corridorKm, double minDirectionCosine,
                             double maxDetourFactor, double detourSlackMinutes, double maxAddedMinutes,
                             int vehicleCapacity) {
    public static MatchingConfig defaults() {
        return new MatchingConfig(3.0, 2.0, 0.7, 0.4, 5, 15, 4);
    }

    public double maxRideMinutes(double directMinutes) {
        return directMinutes * (1 + maxDetourFactor) + detourSlackMinutes;
    }
}
