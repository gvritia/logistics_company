package com.lcorp.android.security;

public final class PasswordPolicy {
    private PasswordPolicy() {
    }

    public static boolean isValid(String password) {
        if (password == null) {
            return false;
        }
        int length = password.codePointCount(0, password.length());
        return length >= 12 && length <= 72
                && password.codePoints().anyMatch(codePoint -> !Character.isWhitespace(codePoint));
    }
}
