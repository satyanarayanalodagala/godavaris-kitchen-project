
package com.godavariskitchen.service;

public interface WhatsAppService {

    void sendTextMessage(
            String phoneNumber,
            String message
    );

}
