package vn.datvexe.ridepool.service;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.datvexe.ridepool.matching.MatchingConfig;
import vn.datvexe.ridepool.matching.TravelTimeModel;
import vn.datvexe.ridepool.sim.Simulator;

@Configuration
class SimulatorConfig {
    @Bean
    Simulator simulator(TravelTimeModel tt, MatchingConfig cfg) { return new Simulator(tt, cfg); }
}
