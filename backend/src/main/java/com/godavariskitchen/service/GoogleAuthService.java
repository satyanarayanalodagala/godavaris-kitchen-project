
package com.godavariskitchen.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Collections;

@Service
public class GoogleAuthService {

    private final GoogleIdTokenVerifier googleIdTokenVerifier;

    // =========================================================
    // CONSTRUCTOR
    // =========================================================

    public GoogleAuthService(
            @Value("${google.oauth.client-id}")
            String googleClientId) {

        if (googleClientId == null || googleClientId.isBlank()) {
            throw new IllegalStateException(
                    "Google Client ID is not configured"
            );
        }

        this.googleIdTokenVerifier =
                new GoogleIdTokenVerifier.Builder(
                        new NetHttpTransport(),
                        GsonFactory.getDefaultInstance()
                )
                .setAudience(
                        Collections.singletonList(googleClientId)
                )
                .build();
    }

    // =========================================================
    // VERIFY GOOGLE ID TOKEN
    // =========================================================

    public GoogleIdToken.Payload verifyGoogleToken(
            String idToken) {

        // -----------------------------------------------------
        // VALIDATE ID TOKEN
        // -----------------------------------------------------

        if (idToken == null || idToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Google ID token is required"
            );
        }

        try {

            // -------------------------------------------------
            // VERIFY TOKEN WITH GOOGLE
            // -------------------------------------------------

            GoogleIdToken verifiedToken =
                    googleIdTokenVerifier.verify(idToken);

            if (verifiedToken == null) {
                throw new IllegalArgumentException(
                        "Invalid or expired Google ID token"
                );
            }

            // -------------------------------------------------
            // GET VERIFIED TOKEN PAYLOAD
            // -------------------------------------------------

            GoogleIdToken.Payload payload =
                    verifiedToken.getPayload();

            // -------------------------------------------------
            // VALIDATE EMAIL
            // -------------------------------------------------

            String email = payload.getEmail();

            if (email == null || email.isBlank()) {
                throw new IllegalArgumentException(
                        "Google account email is missing"
                );
            }

            // -------------------------------------------------
            // VALIDATE EMAIL VERIFICATION
            // -------------------------------------------------

            if (!Boolean.TRUE.equals(
                    payload.getEmailVerified())) {

                throw new IllegalArgumentException(
                        "Google email is not verified"
                );
            }

            // -------------------------------------------------
            // RETURN VERIFIED PAYLOAD
            // -------------------------------------------------

            return payload;

        } catch (GeneralSecurityException | IOException exception) {

            throw new IllegalArgumentException(
                    "Unable to verify Google ID token",
                    exception
            );
        }
    }
}
