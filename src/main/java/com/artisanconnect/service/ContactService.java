package com.artisanconnect.service;

import com.artisanconnect.dto.ContactRequest;
import com.artisanconnect.dto.MessageResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ContactService {

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);

    public MessageResponse submit(ContactRequest request) {
        log.info("Contact enquiry from {} <{}>: {}", request.name(), request.email(), request.message());
        return new MessageResponse("Thank you! Our craft support team will contact you within 24 hours.");
    }
}
