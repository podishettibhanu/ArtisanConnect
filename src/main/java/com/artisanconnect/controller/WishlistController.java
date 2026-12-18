package com.artisanconnect.controller;

import com.artisanconnect.dto.WishlistDTO;
import com.artisanconnect.dto.WishlistRequest;
import com.artisanconnect.service.WishlistService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) { this.wishlistService = wishlistService; }

    @GetMapping
    public ResponseEntity<WishlistDTO> get() { return ResponseEntity.ok(wishlistService.get()); }

    @PostMapping
    public ResponseEntity<WishlistDTO> add(@Valid @RequestBody WishlistRequest request) {
        return ResponseEntity.ok(wishlistService.add(request.productId()));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<WishlistDTO> remove(@PathVariable Long productId) {
        return ResponseEntity.ok(wishlistService.remove(productId));
    }
}
