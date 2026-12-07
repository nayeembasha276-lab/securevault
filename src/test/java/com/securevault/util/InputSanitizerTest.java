package com.securevault.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class InputSanitizerTest {

    @Test
    void sanitize_nullInputReturnsNull() {
        assertNull(InputSanitizer.sanitize(null));
    }

    @Test
    void sanitize_normalTextRemainsUnchanged() {
        assertEquals(
                "SecureVault Password",
                InputSanitizer.sanitize("SecureVault Password")
        );
    }

    @Test
    void sanitize_leadingAndTrailingWhitespaceIsTrimmed() {
        assertEquals(
                "SecureVault",
                InputSanitizer.sanitize("   SecureVault   ")
        );
    }

    @Test
    void sanitize_controlCharactersAreRemoved() {
        assertEquals(
                "SecureVaultSafe",
                InputSanitizer.sanitize("Secure\u0000Vault\u0001Safe\u0007")
        );
    }

    @Test
    void sanitize_newlineCarriageReturnAndTabArePreserved() {
        assertEquals(
                "Secure\nVault\r\nPassword\t123",
                InputSanitizer.sanitize("Secure\nVault\r\nPassword\t123")
        );
    }

    @Test
    void sanitize_mixedControlCharactersAndNormalText() {
        assertEquals(
                "AB\nC\rD\tEF",
                InputSanitizer.sanitize("A\u0000B\nC\rD\tE\u0007F")
        );
    }

    @Test
    void sanitize_emptyStringReturnsEmptyString() {
        assertEquals("", InputSanitizer.sanitize(""));
    }

    @Test
    void sanitize_whitespaceOnlyInputReturnsEmptyString() {
        assertEquals("", InputSanitizer.sanitize("   \t  "));
    }
}

