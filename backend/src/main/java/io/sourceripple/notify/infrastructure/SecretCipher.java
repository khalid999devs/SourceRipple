package io.sourceripple.notify.infrastructure;

import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/** AES-256-GCM for webhook secrets; the random IV is stored in front of the ciphertext. */
@Component
public class SecretCipher {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    public SecretCipher(SourceRippleProperties properties) {
        this.key = parse(properties.encryptionKey());
    }

    public String encrypt(String plain) {
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, iv));
            byte[] sealed = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + sealed.length)
                    .put(iv).put(sealed).array());
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("The secret could not be encrypted.", failure);
        }
    }

    public String decrypt(String stored) {
        byte[] data = Base64.getDecoder().decode(stored);
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, data, 0, IV_BYTES));
            return new String(cipher.doFinal(data, IV_BYTES, data.length - IV_BYTES), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("The secret could not be decrypted.", failure);
        }
    }

    private SecretKey key() {
        if (key == null) {
            throw new IllegalStateException("Set SOURCERIPPLE_ENCRYPTION_KEY to store webhook secrets.");
        }
        return key;
    }

    static SecretKey parse(String configured) {
        if (configured == null || configured.isBlank()) {
            return null;
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(configured.strip());
        } catch (IllegalArgumentException invalid) {
            throw new IllegalStateException("SOURCERIPPLE_ENCRYPTION_KEY must be base64.");
        }
        if (bytes.length != 32) {
            throw new IllegalStateException("SOURCERIPPLE_ENCRYPTION_KEY must decode to 32 bytes.");
        }
        return new SecretKeySpec(bytes, "AES");
    }
}
