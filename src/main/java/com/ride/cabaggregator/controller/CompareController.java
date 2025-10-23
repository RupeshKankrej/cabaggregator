package com.ride.cabaggregator.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ride.cabaggregator.dto.CompareRequestDTO;
import com.ride.cabaggregator.dto.CompareResponseDTO;
import com.ride.cabaggregator.dto.LocationDTO;
import com.ride.cabaggregator.service.CompareService;

@RestController
@RequestMapping("/api/v1/compare")
public class CompareController {
    private final CompareService compareService;

    public CompareController(CompareService compareService) {
        this.compareService = compareService;
    }

    @PostMapping
    public ResponseEntity<CompareResponseDTO> compare(@RequestBody CompareRequestDTO request) {
        var from = new LocationDTO(request.getFromLat(), request.getFromLon());
        var to = new LocationDTO(request.getToLat(), request.getToLon());

        var resp = compareService.compare(from, to);
        return ResponseEntity.ok(resp);
    }
}
