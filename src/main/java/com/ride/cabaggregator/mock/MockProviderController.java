package com.ride.cabaggregator.mock;

import java.util.List;
import java.util.Map;
import java.util.Random;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.MediaType;
import org.springframework.security.access.method.P;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ride.cabaggregator.dto.LocationDTO;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/mock")
public class MockProviderController {
        private final Random rnd = new Random();
        private final WebClient webClient;
        private final ObjectMapper objectMapper;

        @Value("${google.api.key}")
        private String apiKey;

        // Adding the same distance calculation here as well, to mimick the actual
        // providers.
        public MockProviderController(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
                this.webClient = webClientBuilder.baseUrl("https://maps.googleapis.com").build();
                this.objectMapper = objectMapper;
        }

        @Cacheable(value = "distanceCache", key = "#fromLat + ',' + #fromLon + '-' + #toLat + ',' + #toLon")
        public DistanceResult getDistanceAndDuration(double fromLat, double fromLon, double toLat, double toLon) {
                String source = fromLat + "," + fromLon;
                String destination = toLat + "," + toLon;
                String uri = "/maps/api/distancematrix/json?origins=" + source + "&destinations=" + destination
                                + "&key="
                                + apiKey;

                String resp;
                try {
                        resp = webClient.get()
                                        .uri(uriBuilder -> uriBuilder
                                                        .path("/maps/api/distancematrix/json")
                                                        .queryParam("origins", source)
                                                        .queryParam("destinations", destination)
                                                        .queryParam("mode", "driving")
                                                        .queryParam("units", "metric")
                                                        .queryParam("key", apiKey)
                                                        .build())
                                        .retrieve()
                                        .bodyToMono(String.class)
                                        .block();
                } catch (Exception ex) {
                        throw new RuntimeException("Failed to call Distance Matrix API: " + ex.getMessage(), ex);
                }

                if (resp == null) {
                        throw new RuntimeException("Empty response from Distance Matrix API");
                }
                JsonNode json;
                try {
                        json = objectMapper.readTree(resp);
                } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                        throw new RuntimeException("Failed to parse distance matrix response", e);
                }

                String apiStatus = json.path("status").asText(null);
                if (apiStatus == null || !"OK".equals(apiStatus)) {
                        String err = json.path("error_message").asText();
                        throw new RuntimeException(
                                        "Distance Matrix API returned status=" + apiStatus + " message=" + err + " raw="
                                                        + resp);
                }
                String formattedOrigin = json.path("origin_addresses").isArray()
                                && json.path("origin_addresses").size() > 0
                                                ? json.path("origin_addresses").get(0).asText(source)
                                                : source;
                String formattedDestination = json.path("destination_addresses").isArray()
                                && json.path("destination_addresses").size() > 0
                                                ? json.path("destination_addresses").get(0).asText(destination)
                                                : destination;

                JsonNode rows = json.path("rows");
                if (!rows.isArray() || rows.size() == 0) {
                        throw new RuntimeException(
                                        "Unexpected Distance Matrix response structure: missing rows, raw=" + resp);
                }

                JsonNode elements = rows.get(0).path("elements");
                if (!elements.isArray() || elements.size() == 0) {
                        throw new RuntimeException(
                                        "Unexpected Distance Matrix response structure: missing elements, raw=" + resp);
                }

                JsonNode element = elements.get(0);
                String elemStatus = element.path("status").asText(null);
                if (elemStatus == null) {
                        throw new RuntimeException(
                                        "Unexpected Distance Matrix response structure: missing element status, raw="
                                                        + resp);
                }

                if (!"OK".equals(elemStatus)) {
                        if ("ZERO_RESULTS".equals(elemStatus)) {
                                // No route between origin and destination
                                return new DistanceResult(0L, 0L);
                        }
                        throw new RuntimeException(
                                        "Distance Matrix element returned status=" + elemStatus + " raw=" + resp);
                }

                // long meters =
                // json.path("rows").get(0).path("elements").get(0).path("distance").path("value").asLong();
                // long seconds =
                // json.path("rows").get(0).path("elements").get(0).path("duration").path("value").asLong();
                long meters = element.path("distance").path("value").asLong();
                long seconds = element.path("duration").path("value").asLong();

                double km = meters / 1000.0;
                double minutes = seconds / 60.0;
                return new DistanceResult(km, minutes);
        }

        public record DistanceResult(double distanceInKm, double durationInMinutes) {
        }

        @GetMapping(value = "/{provider}/estimate", produces = MediaType.APPLICATION_JSON_VALUE)
        public List<Map<String, Object>> estimate(
                        @PathVariable("provider") String provider,
                        @RequestParam("fromLat") double fromLat,
                        @RequestParam("fromLon") double fromLon,
                        @RequestParam("toLat") double toLat,
                        @RequestParam("toLon") double toLon) {
                DistanceResult result = getDistanceAndDuration(fromLat, fromLon, toLat, toLon);

                return switch (provider.toLowerCase()) {
                        case "ola" -> olaEstimates(result);
                        case "uber" -> uberEstimates(result);
                        case "rapido" -> rapidoEstimates(result);
                        default -> List.of(Map.of("error", "Unknown provider"));
                };
        }

        private List<Map<String, Object>> olaEstimates(DistanceResult rs) {
                log.info("Fetching OLA estimates for distance: {} km", rs.distanceInKm);
                return List.of(
                                Map.of(
                                                "rideType", "Micro",
                                                "estimatedFare", round(rs.distanceInKm * 10 + 20),
                                                "distanceInKm", round(rs.distanceInKm),
                                                "etaSeconds", rs.durationInMinutes * 60,
                                                "provider", "OLA"),
                                Map.of(
                                                "rideType", "Mini",
                                                "estimatedFare", round(rs.distanceInKm * 12 + 30),
                                                "distanceInKm", round(rs.distanceInKm),
                                                "etaSeconds", rs.durationInMinutes * 60,
                                                "provider", "OLA"),
                                Map.of(
                                                "rideType", "Sedan",
                                                "estimatedFare", round(rs.distanceInKm * 16 + 40),
                                                "distanceInKm", round(rs.distanceInKm),
                                                "etaSeconds", rs.durationInMinutes * 60,
                                                "provider", "OLA"));
        }

        private List<Map<String, Object>> uberEstimates(DistanceResult rs) {
                log.info("Fetching UBER estimates for distance: {} km", rs.distanceInKm);
                return List.of(
                                Map.of(
                                                "rideType", "Bike",
                                                "estimatedFare", round(rs.distanceInKm * 6 + 15),
                                                "distanceInKm", round(rs.distanceInKm),
                                                "etaSeconds", 60 + rnd.nextInt(180),
                                                "provider", "UBER"),
                                Map.of(
                                                "rideType", "Mini",
                                                "estimatedFare", round(rs.distanceInKm * 14 + 35),
                                                "distanceInKm", round(rs.distanceInKm),
                                                "etaSeconds", 90 + rnd.nextInt(240),
                                                "provider", "UBER"),
                                Map.of(
                                                "rideType", "XL",
                                                "estimatedFare", round(rs.distanceInKm * 22 + 60),
                                                "distanceInKm", round(rs.distanceInKm),
                                                "etaSeconds", 150 + rnd.nextInt(300),
                                                "provider", "UBER"));
        }

        private List<Map<String, Object>> rapidoEstimates(DistanceResult rs) {
                log.info("Fetching RAPIDO estimates for distance: {} km", rs.distanceInKm);
                return List.of(
                                Map.of(
                                                "rideType", "Bike",
                                                "estimatedFare", round(rs.distanceInKm * 5 + 10),
                                                "distanceInKm", round(rs.distanceInKm),
                                                "etaSeconds", 60 + rnd.nextInt(120),
                                                "provider", "RAPIDO"),
                                Map.of(
                                                "rideType", "Auto",
                                                "estimatedFare", round(rs.distanceInKm * 11 + 25),
                                                "distanceInKm", round(rs.distanceInKm),
                                                "etaSeconds", 120 + rnd.nextInt(240),
                                                "provider", "RAPIDO"));
        }

        private double round(double val) {
                return Math.round(val * 100.0) / 100.0;
        }
}
