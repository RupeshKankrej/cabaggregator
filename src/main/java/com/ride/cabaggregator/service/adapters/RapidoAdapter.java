package com.ride.cabaggregator.service.adapters;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.ride.cabaggregator.config.ProviderProperties;
import com.ride.cabaggregator.dto.FareQuoteDTO;
import com.ride.cabaggregator.dto.LocationDTO;
import com.ride.cabaggregator.model.Provider;
import com.ride.cabaggregator.service.ProviderAdaptor;

@Component
public class RapidoAdapter implements ProviderAdaptor {

    private final WebClient webClient;
    private final ProviderProperties providerProperties;

    public RapidoAdapter(WebClient.Builder webClientBuilder, ProviderProperties providerProperties) {
        this.webClient = webClientBuilder.baseUrl(providerProperties.getRapido().getBaseUrl()).build();
        this.providerProperties = providerProperties;
    }

    @Override
    public CompletableFuture<List<FareQuoteDTO>> getFareQuote(LocationDTO from, LocationDTO to) {
        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/estimate")
                        .queryParam("fromLat", from.lat())
                        .queryParam("fromLon", from.lon())
                        .queryParam("toLat", to.lat())
                        .queryParam("toLon", to.lon())
                        .build())
                .retrieve()
                .bodyToFlux(Map.class)
                .collectList()
                .map(list -> list.stream().map(m -> toFareQuoteDTO(m, Provider.RAPIDO)).toList())
                .toFuture();
    }

    private FareQuoteDTO toFareQuoteDTO(Map<?, ?> m, Provider provider) {
        String rideType = (String) m.get("rideType");
        double estimatedFare = ((Number) m.get("estimatedFare")).doubleValue();
        double distanceInKm = ((Number) m.get("distanceInKm")).doubleValue();
        long etaSeconds = ((Number) m.get("etaSeconds")).longValue();
        return new FareQuoteDTO(provider, rideType, estimatedFare, distanceInKm, etaSeconds);
    }

}
