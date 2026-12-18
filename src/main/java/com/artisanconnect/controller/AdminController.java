package com.artisanconnect.controller;

import com.artisanconnect.dto.*;
import com.artisanconnect.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) { this.adminService = adminService; }

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardDTO> dashboard() {
        return ResponseEntity.ok(adminService.dashboard());
    }

    @GetMapping("/users")
    public ResponseEntity<List<AdminUserDTO>> users() {
        return ResponseEntity.ok(adminService.users());
    }

    @GetMapping("/artisans")
    public ResponseEntity<List<ArtisanDTO>> artisans() {
        return ResponseEntity.ok(adminService.artisans());
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderDTO>> orders() {
        return ResponseEntity.ok(adminService.orders());
    }

    @GetMapping("/activity")
    public ResponseEntity<List<ActivityDTO>> activity() {
        return ResponseEntity.ok(adminService.activity());
    }

    @PutMapping("/users/{id}/status")
    public ResponseEntity<AdminUserDTO> setUserStatus(@PathVariable Long id,
                                                      @Valid @RequestBody UserStatusRequest request) {
        return ResponseEntity.ok(adminService.setUserStatus(id, request.enabled()));
    }

    @PostMapping("/reset-demo")
    public ResponseEntity<MessageResponse> resetDemo() {
        return ResponseEntity.ok(adminService.resetDemo());
    }
}
