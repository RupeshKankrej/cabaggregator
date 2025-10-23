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

@Service
public class CompareService {
    private final List<ProviderAdaptor> adaptors;
    private final ExecutorService executor = Executors.newFixedThreadPool(8);

    public CompareService(List<ProviderAdaptor> adaptors) {
        this.adaptors = adaptors;
    }

    public CompareResponseDTO compare(LocationDTO from, LocationDTO to) {
        try {
            List<CompletableFuture<List<FareQuoteDTO>>> futures = adaptors.stream()
                    .map(adaptors -> CompletableFuture.supplyAsync(() -> {
                        try {
                            return adaptors.getFareQuote(from, to).get(4, java.util.concurrent.TimeUnit.SECONDS);
                        } catch (Exception e) {
                            return List.<FareQuoteDTO>of();
                        }
                    }, executor))
                    .collect(Collectors.toList());
            CompletableFuture<Void> all = CompletableFuture.allOf(
                    futures.toArray(new CompletableFuture[0]));
            all.join();

            List<FareQuoteDTO> aggregated = new ArrayList<>();
            futures.forEach(f -> {
                try {
                    aggregated.addAll(f.get());
                } catch (Exception e) {
                    // Log error if needed
                }
            });
            List<FareQuoteDTO> sortedQuotes = aggregated.stream()
                    .sorted((q1, q2) -> Double.compare(q1.estimatedFare(), q2.estimatedFare()))
                    .collect(Collectors.toList());

            return new CompareResponseDTO(sortedQuotes, Instant.now().toEpochMilli());
        } catch (Exception e) {
            throw new RuntimeException("Failed to compare fares", e);
        } finally {
            executor.shutdown();
        }
    }
}
