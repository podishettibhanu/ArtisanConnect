package com.artisanconnect.controller;

import com.artisanconnect.dto.ContactRequest;
import com.artisanconnect.dto.MessageResponse;
import com.artisanconnect.service.ContactService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/contact")
public class ContactController {

    private final ContactService contactService;

    public ContactController(ContactService contactService) { this.contactService = contactService; }

    @PostMapping
    public ResponseEntity<MessageResponse> submit(@Valid @RequestBody ContactRequest request) {
        return ResponseEntity.ok(contactService.submit(request));
    }
}
