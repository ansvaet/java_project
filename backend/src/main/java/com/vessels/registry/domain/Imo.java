package com.vessels.registry.domain;

public final class Imo {

    private Imo() {
    }

    public static boolean isValid(String imo) {
        if (imo == null || !imo.matches("\\d{7}")) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 6; i++) {
            int digit = imo.charAt(i) - '0';
            sum += digit * (7 - i);
        }
        int checkDigit = imo.charAt(6) - '0';
        return sum % 10 == checkDigit;
    }
}
