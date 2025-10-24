package com.ride.cabaggregator.dto;

import java.util.List;

public record CompareResponseDTO(
        List<FareQuoteDTO> fareQuotes,
        double distanceInKm,
        double durationInMinutes,
        long timeStamp) {

}
