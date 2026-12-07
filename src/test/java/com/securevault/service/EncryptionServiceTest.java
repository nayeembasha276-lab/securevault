package com.securevault.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EncryptionServiceTest {

    private static final String VALID_32_BYTE_AES_KEY =
            Base64.getEncoder().encodeToString(
                    "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));

    private EncryptionService encryptionService;

    @BeforeEach
    void setUp() {
        encryptionService = new EncryptionService(VALID_32_BYTE_AES_KEY);
    }

    @Test
    void encryption_returnsBase64Ciphertext() {
        String ciphertext = encryptionService.encrypt("secure-password");

        assertNotNull(ciphertext);
        assertNotEquals("", ciphertext);
        assertNotEquals("secure-password", ciphertext);
        Base64.getDecoder().decode(ciphertext);
    }

    @Test
    void decryption_returnsOriginalPlaintext() {
        String ciphertext = encryptionService.encrypt("plain-text");

        String plaintext = encryptionService.decrypt(ciphertext);

        assertEquals("plain-text", plaintext);
    }

    @Test
    void encryptionFollowedByDecryption_returnsOriginalPlaintext() {
        String original = "My secret credential value";

        String ciphertext = encryptionService.encrypt(original);
        String decrypted = encryptionService.decrypt(ciphertext);

        assertEquals(original, decrypted);
    }

    @Test
    void repeatedEncryptionOfSamePlaintext_producesDifferentCiphertext() {
        String plaintext = "same-secret";

        String firstCiphertext = encryptionService.encrypt(plaintext);
        String secondCiphertext = encryptionService.encrypt(plaintext);

        assertNotEquals(firstCiphertext, secondCiphertext);
        assertEquals(plaintext, encryptionService.decrypt(firstCiphertext));
        assertEquals(plaintext, encryptionService.decrypt(secondCiphertext));
    }

    @Test
    void decrypt_emptyEncryptedInput_isRejected() {
        assertThrows(RuntimeException.class,
                () -> encryptionService.decrypt(""));
    }

    @Test
    void decrypt_nullEncryptedInput_isRejected() {
        assertThrows(RuntimeException.class,
                () -> encryptionService.decrypt(null));
    }

    @Test
    void decrypt_malformedBase64Input_isRejected() {
        assertThrows(RuntimeException.class,
                () -> encryptionService.decrypt("%%%not-valid-base64%%%"));
    }

    @Test
    void decrypt_tamperedCiphertext_isRejected() {
        byte[] combined = Base64.getDecoder().decode(
                encryptionService.encrypt("tamper-me"));

        combined[combined.length - 1] ^= 1;
        String tamperedCiphertext = Base64.getEncoder().encodeToString(combined);

        assertThrows(RuntimeException.class,
                () -> encryptionService.decrypt(tamperedCiphertext));
    }

    @Test
    void constructor_invalid16ByteAESKey_isRejected() {
        String invalid16ByteKey = Base64.getEncoder().encodeToString(
                "0123456789abcdef".getBytes(StandardCharsets.UTF_8));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new EncryptionService(invalid16ByteKey));

        assertEquals("AES-256 key must be exactly 32 bytes", exception.getMessage());
    }
}

