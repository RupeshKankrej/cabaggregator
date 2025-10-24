package com.ride.cabaggregator.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.ride.cabaggregator.dto.CompareResponseDTO;
import com.ride.cabaggregator.dto.FareQuoteDTO;
import com.ride.cabaggregator.dto.LocationDTO;
import com.ride.cabaggregator.service.DistanceService.DistanceResult;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class CompareService {
    private final List<ProviderAdaptor> adaptors;
    private final DistanceService distanceService;

    public CompareService(List<ProviderAdaptor> adaptors, DistanceService distanceService) {
        this.adaptors = adaptors;
        this.distanceService = distanceService;
    }

    public CompareResponseDTO compare(LocationDTO from, LocationDTO to) {
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            DistanceResult distanceData = distanceService.getDistanceAndDuration(from, to);

            if (adaptors == null) {
                log.error("Adaptors list is null");
                throw new RuntimeException("Adaptors list is null");
            }
            log.info("Calling adaptors with count: {}", adaptors.size());

            List<CompletableFuture<List<FareQuoteDTO>>> futures = adaptors.stream()
                    .map(adaptor -> CompletableFuture.supplyAsync(() -> {
                        try {
                            log.info("Calling adaptor: {}", adaptor.getClass().getSimpleName());
                            List<FareQuoteDTO> result = adaptor.getFareQuote(from, to).get(4,
                                    java.util.concurrent.TimeUnit.SECONDS);
                            log.info("Received response from adaptor: {}", adaptor.getClass().getSimpleName());
                            return result;
                        } catch (Exception e) {
                            log.error("Error in adaptor: " + adaptor.getClass().getSimpleName(), e);
                            return List.<FareQuoteDTO>of();
                        }
                    }, executor))
                    .collect(Collectors.toList());
            CompletableFuture<Void> all = CompletableFuture.allOf(
                    futures.toArray(new CompletableFuture[0]));
            try {
                all.join();
                log.info("All adaptor responses received");
            } catch (Exception e) {
                log.error("Error waiting for adaptor responses", e);
                throw e;
            }

            List<FareQuoteDTO> aggregated = new ArrayList<>();
            futures.forEach(f -> {
                try {
                    aggregated.addAll(f.get());
                } catch (Exception e) {
                    log.error("Error getting results from future", e);
                }
            });
            List<FareQuoteDTO> sortedQuotes = aggregated.stream()
                    .sorted((q1, q2) -> Double.compare(q1.estimatedFare(), q2.estimatedFare()))
                    .collect(Collectors.toList());

            return new CompareResponseDTO(sortedQuotes, distanceData.distanceInKm(), distanceData.durationInMinutes(),
                    Instant.now().toEpochMilli());
        } catch (Exception e) {
            log.error("Exception in compare method", e);
            throw new RuntimeException("Failed to compare fares", e);
        } finally {
            try {
                log.info("Shutting down executor service");
                executor.shutdown();
                if (!executor.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS)) {
                    log.warn("Executor did not terminate in the specified time.");
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                log.error("Executor shutdown interrupted", e);
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}
