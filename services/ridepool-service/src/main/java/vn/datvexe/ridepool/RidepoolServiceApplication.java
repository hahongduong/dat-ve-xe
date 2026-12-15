package vn.datvexe.ridepool;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.datvexe.common.web.CurrentUserResolver;
import vn.datvexe.common.web.GlobalExceptionHandler;
import vn.datvexe.ridepool.matching.HaversineTravelTime;
import vn.datvexe.ridepool.matching.MatchingConfig;
import vn.datvexe.ridepool.matching.TravelTimeModel;
import vn.datvexe.ridepool.service.RidePoolProperties;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableJpaRepositories(considerNestedRepositories = true)
@Import({GlobalExceptionHandler.class, CurrentUserResolver.class})
public class RidepoolServiceApplication {
    public static void main(String[] args) { SpringApplication.run(RidepoolServiceApplication.class, args); }

    @Bean
    TransactionTemplate transactionTemplate(PlatformTransactionManager tm) { return new TransactionTemplate(tm); }

    /** Doi sang OSRM (duong bo that) chi can cung cap bean TravelTimeModel khac. */
    @Bean
    TravelTimeModel travelTimeModel() { return HaversineTravelTime.urban(); }

    @Bean
    MatchingConfig matchingConfig(RidePoolProperties p) {
        return new MatchingConfig(p.pickupRadiusKm(), p.corridorKm(), p.minDirectionCosine(), p.maxDetourFactor(),
                p.detourSlackMinutes(), p.maxAddedMinutes(), p.vehicleCapacity());
    }
}
