
package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.ContactInformationRequest;
import com.godavariskitchen.dto.response.ContactInformationResponse;

import java.util.List;

public interface ContactInformationService {

    ContactInformationResponse createContactInformation(
            ContactInformationRequest request);

    List<ContactInformationResponse> getAllContactInformation();

    List<ContactInformationResponse> getActiveContactInformation();

    ContactInformationResponse getContactInformationById(Long id);

    ContactInformationResponse updateContactInformation(
            Long id,
            ContactInformationRequest request);

    void deleteContactInformation(Long id);
}
