package com.ride.cabaggregator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;

@Component
@ConfigurationProperties(prefix = "providers")
@Data
public class ProviderProperties {
    private ProviderProps ola = new ProviderProps();
    private ProviderProps uber = new ProviderProps();
    private ProviderProps rapido = new ProviderProps();

    @Data
    public static class ProviderProps {
        private String baseUrl;
        private String apiKey;
    }

}
