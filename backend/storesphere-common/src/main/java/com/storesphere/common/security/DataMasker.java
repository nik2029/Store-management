package com.storesphere.common.security;

/**
 * Utility for masking PII, financial identifiers, and credentials in logs and audit records.
 */
public final class DataMasker {

    private DataMasker() {
    }

    public static String maskEmail(String email) {
        if (email == null || email.isBlank()) {
            return "***";
        }
        int atIdx = email.indexOf('@');
        if (atIdx <= 0) {
            return "***";
        }
        String local = email.substring(0, atIdx);
        String domain = email.substring(atIdx);
        if (local.length() == 1) {
            return "*" + domain;
        }
        return local.charAt(0) + "***" + local.charAt(local.length() - 1) + domain;
    }

    public static String maskPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return "***";
        }
        String trimmed = phone.trim();
        if (trimmed.length() <= 4) {
            return "****";
        }
        return "*".repeat(trimmed.length() - 4) + trimmed.substring(trimmed.length() - 4);
    }

    public static String maskTaxId(String taxId) {
        if (taxId == null || taxId.isBlank()) {
            return "***";
        }
        String trimmed = taxId.trim();
        if (trimmed.length() <= 6) {
            return "******";
        }
        return trimmed.substring(0, 2) + "*".repeat(trimmed.length() - 6) + trimmed.substring(trimmed.length() - 4);
    }

    public static String maskSecret(String token) {
        if (token == null || token.isBlank()) {
            return "[REDACTED]";
        }
        return "[REDACTED:" + token.length() + "chars]";
    }
}
