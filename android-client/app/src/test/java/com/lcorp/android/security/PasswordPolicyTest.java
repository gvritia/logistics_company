package com.lcorp.android.security;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PasswordPolicyTest {
    @Test
    public void enforcesBothLengthBoundaries() {
        assertFalse(PasswordPolicy.isValid("a".repeat(11)));
        assertTrue(PasswordPolicy.isValid("a".repeat(12)));
        assertTrue(PasswordPolicy.isValid("a".repeat(72)));
        assertFalse(PasswordPolicy.isValid("a".repeat(73)));
    }

    @Test
    public void countsUnicodeCodePointsAndRejectsBlankValues() {
        assertTrue(PasswordPolicy.isValid("я".repeat(12)));
        assertFalse(PasswordPolicy.isValid("🦉".repeat(11)));
        assertTrue(PasswordPolicy.isValid("🦉".repeat(12)));
        assertFalse(PasswordPolicy.isValid(" ".repeat(12)));
        assertFalse(PasswordPolicy.isValid(null));
    }
}
