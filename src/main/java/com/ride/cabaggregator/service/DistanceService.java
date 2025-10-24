package com.ride.cabaggregator.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ride.cabaggregator.dto.LocationDTO;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class DistanceService {
    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${google.api.key}")
    private String apiKey;

    public DistanceService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.baseUrl("https://maps.googleapis.com").build();
        this.objectMapper = objectMapper;
    }

    @Cacheable(value = "distanceCache", key = "#from.lat() + ',' + #from.lon() + '-' + #to.lat() + ',' + #to.lon()")
    public DistanceResult getDistanceAndDuration(LocationDTO from, LocationDTO to) {
        String source = from.lat() + "," + from.lon();
        String destination = to.lat() + "," + to.lon();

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
                    "Distance Matrix API returned status=" + apiStatus + " message=" + err + " raw=" + resp);
        }

        String formattedOrigin = json.path("origin_addresses").isArray() && json.path("origin_addresses").size() > 0
                ? json.path("origin_addresses").get(0).asText(source)
                : source;
        String formattedDestination = json.path("destination_addresses").isArray()
                && json.path("destination_addresses").size() > 0
                        ? json.path("destination_addresses").get(0).asText(destination)
                        : destination;

        JsonNode rows = json.path("rows");
        if (!rows.isArray() || rows.size() == 0) {
            throw new RuntimeException("Unexpected Distance Matrix response structure: missing rows, raw=" + resp);
        }

        JsonNode elements = rows.get(0).path("elements");
        if (!elements.isArray() || elements.size() == 0) {
            throw new RuntimeException("Unexpected Distance Matrix response structure: missing elements, raw=" + resp);
        }

        JsonNode element = elements.get(0);
        String elemStatus = element.path("status").asText(null);
        if (elemStatus == null) {
            throw new RuntimeException(
                    "Unexpected Distance Matrix response structure: missing element status, raw=" + resp);
        }

        if (!"OK".equals(elemStatus)) {
            if ("ZERO_RESULTS".equals(elemStatus)) {
                return new DistanceResult(0L, 0L);
            }
            throw new RuntimeException("Distance Matrix element returned status=" + elemStatus + " raw=" + resp);
        }

        long meters = element.path("distance").path("value").asLong();
        long seconds = element.path("duration").path("value").asLong();

        double km = meters / 1000.0;
        double minutes = seconds / 60.0;
        return new DistanceResult(km, minutes);
    }

    public record DistanceResult(double distanceInKm, double durationInMinutes) implements java.io.Serializable {
    }

}