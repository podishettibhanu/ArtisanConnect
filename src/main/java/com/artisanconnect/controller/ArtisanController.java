package com.artisanconnect.controller;

import com.artisanconnect.dto.*;
import com.artisanconnect.service.ArtisanService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/artisans")
public class ArtisanController {

    private final ArtisanService artisanService;

    public ArtisanController(ArtisanService artisanService) { this.artisanService = artisanService; }

    @GetMapping
    public ResponseEntity<List<ArtisanDTO>> all() {
        return ResponseEntity.ok(artisanService.all());
    }

    @GetMapping("/me")
    public ResponseEntity<ArtisanDTO> me() {
        return ResponseEntity.ok(artisanService.me());
    }

    @GetMapping("/me/products")
    public ResponseEntity<List<ProductDTO>> myProducts() {
        return ResponseEntity.ok(artisanService.myProducts());
    }

    @GetMapping("/me/stats")
    public ResponseEntity<ArtisanStatsDTO> stats() {
        return ResponseEntity.ok(artisanService.stats());
    }

    @GetMapping("/me/orders")
    public ResponseEntity<List<OrderDTO>> myOrders() {
        return ResponseEntity.ok(artisanService.myOrders());
    }

    @PutMapping("/profile")
    public ResponseEntity<UserDTO> updateProfile(@Valid @RequestBody ArtisanProfileRequest request) {
        return ResponseEntity.ok(artisanService.updateProfile(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ArtisanDTO> byId(@PathVariable Long id) {
        return ResponseEntity.ok(artisanService.byId(id));
    }
}
