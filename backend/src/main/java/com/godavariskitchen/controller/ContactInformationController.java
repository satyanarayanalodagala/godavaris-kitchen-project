
package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.ContactInformationRequest;
import com.godavariskitchen.dto.response.ContactInformationResponse;
import com.godavariskitchen.service.ContactInformationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/contact-information")
public class ContactInformationController {

    private final ContactInformationService contactInformationService;

    public ContactInformationController(
            ContactInformationService contactInformationService) {
        this.contactInformationService = contactInformationService;
    }

    // Public endpoint: get active contact information for the footer
    @GetMapping("/active")
    public ResponseEntity<List<ContactInformationResponse>>
            getActiveContactInformation() {

        return ResponseEntity.ok(
                contactInformationService.getActiveContactInformation());
    }

    // Admin endpoint: get all contact information
    @GetMapping
    public ResponseEntity<List<ContactInformationResponse>>
            getAllContactInformation() {

        return ResponseEntity.ok(
                contactInformationService.getAllContactInformation());
    }

    // Admin endpoint: get contact information by ID
    @GetMapping("/{id}")
    public ResponseEntity<ContactInformationResponse>
            getContactInformationById(@PathVariable Long id) {

        return ResponseEntity.ok(
                contactInformationService.getContactInformationById(id));
    }

    // Admin endpoint: create contact information
    @PostMapping
    public ResponseEntity<ContactInformationResponse>
            createContactInformation(
                    @Valid @RequestBody ContactInformationRequest request) {

        ContactInformationResponse response =
                contactInformationService.createContactInformation(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Admin endpoint: update contact information
    @PutMapping("/{id}")
    public ResponseEntity<ContactInformationResponse>
            updateContactInformation(
                    @PathVariable Long id,
                    @Valid @RequestBody ContactInformationRequest request) {

        return ResponseEntity.ok(
                contactInformationService.updateContactInformation(id, request));
    }

    // Admin endpoint: delete contact information
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteContactInformation(
            @PathVariable Long id) {

        contactInformationService.deleteContactInformation(id);

        return ResponseEntity.noContent().build();
    }
}
