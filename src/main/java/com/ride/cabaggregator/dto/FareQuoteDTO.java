package com.ride.cabaggregator.dto;

import com.ride.cabaggregator.model.Provider;

public record FareQuoteDTO(
        Provider provider,
        String rideType,
        double estimatedFare,
        double distanceInKm,
        long etaSeconds) {
}
