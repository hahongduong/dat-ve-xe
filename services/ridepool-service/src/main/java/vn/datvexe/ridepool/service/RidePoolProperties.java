package vn.datvexe.ridepool.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import vn.datvexe.ridepool.matching.BatchMatcher;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "app.ridepool")
public record RidePoolProperties(int batchSeconds, BatchMatcher.Strategy strategy, double pickupRadiusKm, double corridorKm,
                                 double minDirectionCosine, double maxDetourFactor, double detourSlackMinutes,
                                 double maxAddedMinutes, int vehicleCapacity, BigDecimal baseFare, BigDecimal farePerKm,
                                 BigDecimal poolDiscount, BigDecimal platformCommission) {}
