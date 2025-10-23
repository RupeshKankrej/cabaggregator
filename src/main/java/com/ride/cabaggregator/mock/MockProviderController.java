package com.ride.cabaggregator.mock;

import java.util.List;
import java.util.Map;
import java.util.Random;

import org.springframework.http.MediaType;
import org.springframework.security.access.method.P;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/mock")
public class MockProviderController {
    private final Random rnd = new Random();

    @GetMapping(value = "/{provider}/estimate", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<Map<String, Object>> estimate(
            @PathVariable("provider") String provider,
            @RequestParam("fromLat") double fromLat,
            @RequestParam("fromLon") double fromLon,
            @RequestParam("toLat") double toLat,
            @RequestParam("toLon") double toLon) {
        double dx = toLat - fromLat;
        double dy = toLon - fromLon;
        double approxKm = Math.max(0.5, Math.sqrt(dx * dx + dy * dy) * 111); // rough conversion

        return switch (provider.toLowerCase()) {
            case "ola" -> olaEstimates(approxKm);
            case "uber" -> uberEstimates(approxKm);
            case "rapido" -> rapidoEstimates(approxKm);
            default -> List.of(Map.of("error", "Unknown provider"));
        };
    }

    private List<Map<String, Object>> olaEstimates(double km) {
        log.info("Fetching OLA estimates for distance: {} km", km);
        return List.of(
                Map.of(
                        "rideType", "Micro",
                        "estimatedFare", round(km * 10 + 20),
                        "distanceInKm", round(km),
                        "etaSeconds", 60 + rnd.nextInt(240),
                        "provider", "OLA"),
                Map.of(
                        "rideType", "Mini",
                        "estimatedFare", round(km * 12 + 30),
                        "distanceInKm", round(km),
                        "etaSeconds", 90 + rnd.nextInt(240),
                        "provider", "OLA"),
                Map.of(
                        "rideType", "Sedan",
                        "estimatedFare", round(km * 16 + 40),
                        "distanceInKm", round(km),
                        "etaSeconds", 120 + rnd.nextInt(300),
                        "provider", "OLA"));
    }

    private List<Map<String, Object>> uberEstimates(double km) {
        log.info("Fetching UBER estimates for distance: {} km", km);
        return List.of(
                Map.of(
                        "rideType", "Bike",
                        "estimatedFare", round(km * 6 + 15),
                        "distanceInKm", round(km),
                        "etaSeconds", 60 + rnd.nextInt(180),
                        "provider", "UBER"),
                Map.of(
                        "rideType", "Mini",
                        "estimatedFare", round(km * 14 + 35),
                        "distanceInKm", round(km),
                        "etaSeconds", 90 + rnd.nextInt(240),
                        "provider", "UBER"),
                Map.of(
                        "rideType", "XL",
                        "estimatedFare", round(km * 22 + 60),
                        "distanceInKm", round(km),
                        "etaSeconds", 150 + rnd.nextInt(300),
                        "provider", "UBER"));
    }

    private List<Map<String, Object>> rapidoEstimates(double km) {
        log.info("Fetching RAPIDO estimates for distance: {} km", km);
        return List.of(
                Map.of(
                        "rideType", "Bike",
                        "estimatedFare", round(km * 5 + 10),
                        "distanceInKm", round(km),
                        "etaSeconds", 60 + rnd.nextInt(120),
                        "provider", "RAPIDO"),
                Map.of(
                        "rideType", "Auto",
                        "estimatedFare", round(km * 11 + 25),
                        "distanceInKm", round(km),
                        "etaSeconds", 120 + rnd.nextInt(240),
                        "provider", "RAPIDO"));
    }

    private double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
