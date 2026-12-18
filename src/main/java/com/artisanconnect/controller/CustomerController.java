package com.artisanconnect.controller;

import com.artisanconnect.dto.*;
import com.artisanconnect.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/customers/me")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) { this.customerService = customerService; }

    @GetMapping
    public ResponseEntity<CustomerDTO> me() { return ResponseEntity.ok(customerService.me()); }

    @PutMapping
    public ResponseEntity<UserDTO> update(@Valid @RequestBody CustomerProfileRequest request) {
        return ResponseEntity.ok(customerService.update(request));
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderDTO>> orders() { return ResponseEntity.ok(customerService.orders()); }

    @GetMapping("/addresses")
    public ResponseEntity<List<AddressDTO>> addresses() { return ResponseEntity.ok(customerService.addresses()); }

    @PostMapping("/addresses")
    public ResponseEntity<AddressDTO> addAddress(@Valid @RequestBody AddressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.addAddress(request));
    }
}
