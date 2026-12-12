package com.lcorp.android.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class RefreshTokenStore {
    private static final String KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "logistics_refresh_token";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String ENTRY = "encrypted_refresh";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SharedPreferences preferences;

    RefreshTokenStore(Context context) {
        preferences = context.getSharedPreferences("logistics_session", Context.MODE_PRIVATE);
    }

    String read() throws SessionFailure {
        String value = preferences.getString(ENTRY, null);
        if (value == null) {
            return null;
        }
        try {
            ByteBuffer payload = ByteBuffer.wrap(Base64.decode(value, Base64.NO_WRAP));
            if (payload.remaining() <= IV_BYTES + TAG_BITS / 8) {
                throw new GeneralSecurityException("Incomplete ciphertext");
            }
            byte[] iv = new byte[IV_BYTES];
            payload.get(iv);
            byte[] ciphertext = new byte[payload.remaining()];
            payload.get(ciphertext);
            KeyStore store = openKeyStore();
            if (!(store.getKey(KEY_ALIAS, null) instanceof SecretKey key)) {
                throw new GeneralSecurityException("Missing encryption key");
            }
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IOException | IllegalArgumentException exception) {
            clear();
            throw new SessionFailure(SessionFailure.Reason.SECURE_STORAGE);
        }
    }

    void write(String token) throws SessionFailure {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey());
            byte[] iv = cipher.getIV();
            if (iv.length != IV_BYTES) {
                throw new GeneralSecurityException("Unexpected GCM IV size");
            }
            byte[] ciphertext = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));
            byte[] payload = ByteBuffer.allocate(iv.length + ciphertext.length)
                    .put(iv).put(ciphertext).array();
            String value = Base64.encodeToString(payload, Base64.NO_WRAP);
            if (!preferences.edit().putString(ENTRY, value).commit()) {
                throw new IOException("Could not persist session");
            }
        } catch (GeneralSecurityException | IOException exception) {
            throw new SessionFailure(SessionFailure.Reason.SECURE_STORAGE);
        }
    }

    void clear() {
        if (!preferences.edit().remove(ENTRY).commit()) {
            try {
                openKeyStore().deleteEntry(KEY_ALIAS);
            } catch (GeneralSecurityException | IOException ignored) {
                // The in-memory session is cleared by the caller.
            }
        }
    }

    private SecretKey encryptionKey() throws GeneralSecurityException, IOException {
        KeyStore store = openKeyStore();
        if (store.getKey(KEY_ALIAS, null) instanceof SecretKey key) {
            return key;
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return generator.generateKey();
    }

    private KeyStore openKeyStore() throws GeneralSecurityException, IOException {
        KeyStore store = KeyStore.getInstance(KEYSTORE);
        store.load(null);
        return store;
    }
}
