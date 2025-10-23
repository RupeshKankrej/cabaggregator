package com.ride.cabaggregator.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ride.cabaggregator.dto.LocationDTO;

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

    @Cacheable(value="distanceCache", key="#from.lat() + '-' + #from.lon() + '-' + #to.lat() + '-' + #to.lon()")
    public DistanceResult getDistanceAndDuration(LocationDTO from, LocationDTO to) {
        String source = from.lat() + "," + from.lon();
        String destination = to.lat() + "," + to.lon();
        String uri = "/maps/api/distancematrix/json?origins=" + source + "&destinations="+ destination +"&key=" + apiKey;

        String resp = webClient.get().uri(uri).retrieve().bodyToMono(String.class).block();
        JsonNode json;
        try {
            json = objectMapper.readTree(resp);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new RuntimeException("Failed to parse distance matrix response", e);
        }

        long meters = json.path("rows").get(0).path("elements").get(0).path("distance").path("value").asLong();
        long seconds = json.path("rows").get(0).path("elements").get(0).path("duration").path("value").asLong();

        double km = meters / 1000.0;
        double minutes = seconds / 60.0;
        return new DistanceResult(km, minutes);
    }

    public record DistanceResult(double distanceInKm, double durationInMinutes) {}

}