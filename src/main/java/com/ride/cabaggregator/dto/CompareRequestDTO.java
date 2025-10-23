package com.ride.cabaggregator.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CompareRequestDTO {
    private double fromLat;
    private double fromLon;
    private double toLat;
    private double toLon;
}
