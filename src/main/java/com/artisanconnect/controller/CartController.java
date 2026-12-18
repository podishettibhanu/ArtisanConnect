package com.artisanconnect.controller;

import com.artisanconnect.dto.CartDTO;
import com.artisanconnect.dto.CartItemRequest;
import com.artisanconnect.dto.QuantityRequest;
import com.artisanconnect.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) { this.cartService = cartService; }

    @GetMapping
    public ResponseEntity<CartDTO> cart() { return ResponseEntity.ok(cartService.getCart()); }

    @PostMapping("/items")
    public ResponseEntity<CartDTO> add(@Valid @RequestBody CartItemRequest request) {
        return ResponseEntity.ok(cartService.addItem(request));
    }

    @PutMapping("/items/{id}")
    public ResponseEntity<CartDTO> update(@PathVariable Long id, @Valid @RequestBody QuantityRequest request) {
        return ResponseEntity.ok(cartService.updateItem(id, request));
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<CartDTO> remove(@PathVariable Long id) {
        return ResponseEntity.ok(cartService.removeItem(id));
    }
}
