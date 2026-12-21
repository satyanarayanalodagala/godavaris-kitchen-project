
package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.request.ContactInformationRequest;
import com.godavariskitchen.dto.response.ContactInformationResponse;
import com.godavariskitchen.entity.ContactInformation;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.ContactInformationRepository;
import com.godavariskitchen.service.ContactInformationService;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ContactInformationServiceImpl
        implements ContactInformationService {

    private final ContactInformationRepository contactInformationRepository;

    public ContactInformationServiceImpl(
            ContactInformationRepository contactInformationRepository) {
        this.contactInformationRepository = contactInformationRepository;
    }

    @Override
    public ContactInformationResponse createContactInformation(
            ContactInformationRequest request) {

        ContactInformation contactInformation = new ContactInformation();

        contactInformation.setRestaurantName(request.getRestaurantName());
        contactInformation.setEmail(request.getEmail());
        contactInformation.setPhoneNumber(request.getPhoneNumber());
        contactInformation.setAddress(request.getAddress());
        contactInformation.setWebsiteUrl(request.getWebsiteUrl());
        contactInformation.setFooterText(request.getFooterText());
        contactInformation.setActive(
                request.getActive() == null ? true : request.getActive());

        ContactInformation savedContactInformation =
                contactInformationRepository.save(contactInformation);

        return ContactInformationResponse.fromEntity(
                savedContactInformation);
    }

    @Override
    public List<ContactInformationResponse> getAllContactInformation() {
        return contactInformationRepository.findAll()
                .stream()
                .map(ContactInformationResponse::fromEntity)
                .toList();
    }

    @Override
    public List<ContactInformationResponse> getActiveContactInformation() {
        return contactInformationRepository.findByActiveTrue()
                .stream()
                .map(ContactInformationResponse::fromEntity)
                .toList();
    }

    @Override
    public ContactInformationResponse getContactInformationById(Long id) {
        ContactInformation contactInformation =
                contactInformationRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Contact Information not found with ID: " + id));

        return ContactInformationResponse.fromEntity(contactInformation);
    }

    @Override
    public ContactInformationResponse updateContactInformation(
            Long id,
            ContactInformationRequest request) {

        ContactInformation contactInformation =
                contactInformationRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Contact Information not found with ID: " + id));

        contactInformation.setRestaurantName(request.getRestaurantName());
        contactInformation.setEmail(request.getEmail());
        contactInformation.setPhoneNumber(request.getPhoneNumber());
        contactInformation.setAddress(request.getAddress());
        contactInformation.setWebsiteUrl(request.getWebsiteUrl());
        contactInformation.setFooterText(request.getFooterText());

        if (request.getActive() != null) {
            contactInformation.setActive(request.getActive());
        }

        ContactInformation updatedContactInformation =
                contactInformationRepository.save(contactInformation);

        return ContactInformationResponse.fromEntity(
                updatedContactInformation);
    }

    @Override
    public void deleteContactInformation(Long id) {
        ContactInformation contactInformation =
                contactInformationRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Contact Information not found with ID: " + id));

        contactInformationRepository.delete(contactInformation);
    }
}
