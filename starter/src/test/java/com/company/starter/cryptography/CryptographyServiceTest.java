package com.company.starter.cryptography;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = CryptographyService.class, properties = "cryptography.password=SuperSecretPassword")
class CryptographyServiceTest {
    @Autowired
    CryptographyService cryptographyService;

    @Test
    void shouldReturnOriginalValueWhenDecryptingEncryptedValue() {
        final var salt = cryptographyService.salt();
        final var encrypted = cryptographyService.encrypt("value", salt);
        Assertions.assertThat(encrypted).isNotEqualTo("value");
        Assertions.assertThat(cryptographyService.decrypt(encrypted, salt)).isEqualTo("value");
    }
}
