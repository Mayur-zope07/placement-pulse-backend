package com.placementpulse.tracker.service;

import org.jasypt.encryption.StringEncryptor;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TokenEncryptionService {

    private final StringEncryptor stringEncryptor;

    public String encrypt(String plainText) {
        if (plainText == null) return null;
        return stringEncryptor.encrypt(plainText);
    }

    public String decrypt(String encryptedText) {
        if (encryptedText == null) return null;
        return stringEncryptor.decrypt(encryptedText);
    }
}
