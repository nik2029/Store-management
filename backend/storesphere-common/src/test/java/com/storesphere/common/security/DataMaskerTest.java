package com.storesphere.common.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DataMaskerTest {

    @Test
    void masksEmailSafelyIncludingSingleCharAndNull() {
        assertThat(DataMasker.maskEmail("abhivyakt@storesphere.io")).isEqualTo("a***t@storesphere.io");
        assertThat(DataMasker.maskEmail("a@storesphere.io")).isEqualTo("*@storesphere.io");
        assertThat(DataMasker.maskEmail("invalid")).isEqualTo("***");
        assertThat(DataMasker.maskEmail(null)).isEqualTo("***");
    }

    @Test
    void masksPhoneNumbersWithShortStringGuard() {
        assertThat(DataMasker.maskPhone("+919876543210")).isEqualTo("*********3210");
        assertThat(DataMasker.maskPhone("1234")).isEqualTo("****");
        assertThat(DataMasker.maskPhone("")).isEqualTo("***");
    }

    @Test
    void masksTaxIdAndSecrets() {
        assertThat(DataMasker.maskTaxId("27AABCU9603R1ZM")).isEqualTo("27*********R1ZM");
        assertThat(DataMasker.maskTaxId("123456")).isEqualTo("******");
        assertThat(DataMasker.maskSecret("super-secret-jwt")).isEqualTo("[REDACTED:16chars]");
        assertThat(DataMasker.maskSecret(null)).isEqualTo("[REDACTED]");
    }
}
