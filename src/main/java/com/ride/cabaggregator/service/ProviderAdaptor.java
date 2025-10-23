package com.ride.cabaggregator.service;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.ride.cabaggregator.dto.FareQuoteDTO;
import com.ride.cabaggregator.dto.LocationDTO;

public interface ProviderAdaptor {
    CompletableFuture<List<FareQuoteDTO>> getFareQuote(LocationDTO from, LocationDTO to);
}
