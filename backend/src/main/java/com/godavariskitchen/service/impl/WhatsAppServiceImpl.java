
package com.godavariskitchen.service.impl;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import org.json.JSONObject;

import com.godavariskitchen.service.WhatsAppService;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class WhatsAppServiceImpl implements WhatsAppService {

    @Value("${whatsapp.api.enabled:false}")
    private boolean whatsappEnabled;

    @Value("${whatsapp.api.url:https://graph.facebook.com/v21.0}")
    private String whatsappApiUrl;

    @Value("${whatsapp.phone.number.id:}")
    private String whatsappPhoneNumberId;

    @Value("${whatsapp.access.token:}")
    private String whatsappAccessToken;

    private final RestTemplate restTemplate;

    public WhatsAppServiceImpl() {
        this.restTemplate = new RestTemplate();
    }

    // ==========================================
    // SEND WHATSAPP TEXT MESSAGE
    // Module 16 - Features #251 to #257
    // ==========================================

    @Override
    public void sendTextMessage(
            String phoneNumber,
            String message) {

        // VALIDATE PHONE NUMBER

        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "WhatsApp phone number cannot be empty");
        }

        // VALIDATE MESSAGE

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "WhatsApp message cannot be empty");
        }

        String targetPhone = phoneNumber.replaceAll("[^0-9]", "");

        if (targetPhone.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid WhatsApp phone number");
        }

        // SANDBOX MODE

        if (!whatsappEnabled) {
            log.info(
                    "WhatsApp sandbox message for {}: {}",
                    targetPhone,
                    message);
            return;
        }

        // VALIDATE CONFIGURATION

        if (whatsappPhoneNumberId == null
                || whatsappPhoneNumberId.isBlank()
                || whatsappAccessToken == null
                || whatsappAccessToken.isBlank()) {

            throw new IllegalStateException(
                    "WhatsApp API configuration is incomplete");
        }

        // CREATE API ENDPOINT

        String endpoint =
                whatsappApiUrl
                        + "/"
                        + whatsappPhoneNumberId
                        + "/messages";

        // CREATE HEADERS

        HttpHeaders headers = new HttpHeaders();

        headers.setBearerAuth(whatsappAccessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        // CREATE REQUEST BODY

        Map<String, Object> requestBody = new HashMap<>();

        requestBody.put("messaging_product", "whatsapp");
        requestBody.put("to", targetPhone);
        requestBody.put("type", "text");

        requestBody.put(
                "text",
                Map.of(
                        "preview_url", false,
                        "body", message
                )
        );

        // SEND WHATSAPP MESSAGE

        try {

            HttpEntity<Map<String, Object>> request =
                    new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response =
                    restTemplate.postForEntity(
                            endpoint,
                            request,
                            String.class);

            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new RuntimeException(
                        "WhatsApp API request failed: "
                                + response.getStatusCode());
            }

            log.info(
                    "WhatsApp message accepted by API for {}",
                    targetPhone);

            // LOG MESSAGE ID WHEN AVAILABLE

            if (response.getBody() != null) {

                JSONObject json =
                        new JSONObject(response.getBody());

                if (json.has("messages")) {

                    String messageId =
                            json.getJSONArray("messages")
                                    .getJSONObject(0)
                                    .optString("id");

                    log.info(
                            "WhatsApp message ID: {}",
                            messageId);
                }
            }

        } catch (Exception exception) {

            log.error(
                    "WhatsApp message sending failed for {}",
                    targetPhone,
                    exception);

            throw new RuntimeException(
                    "Failed to send WhatsApp message",
                    exception);
        }
    }
}
