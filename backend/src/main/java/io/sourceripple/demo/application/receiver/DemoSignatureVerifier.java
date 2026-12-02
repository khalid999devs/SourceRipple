package io.sourceripple.demo.application.receiver;

import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "sourceripple.demo.enabled", havingValue = "true")
public class DemoSignatureVerifier {

    private static final long WINDOW_SECONDS = 300;
    private static final String ALGORITHM = "HmacSHA256";
    private final byte[] secret;
    private final Clock clock;

    public DemoSignatureVerifier(SourceRippleProperties properties, Clock clock) {
        String configured = properties.demo().webhookSecret();
        this.secret = configured == null || configured.isBlank()
                ? new byte[0] : configured.getBytes(StandardCharsets.UTF_8);
        this.clock = clock;
    }

    public Result verify(String timestamp, String signature, byte[] body) {
        if (secret.length == 0) {
            return Result.SECRET_UNAVAILABLE;
        }
        if (timestamp == null || !timestamp.matches("[0-9]{1,12}")) {
            return Result.INVALID_TIMESTAMP;
        }
        long signedAt = Long.parseLong(timestamp);
        long now = clock.instant().getEpochSecond();
        if (signedAt < now - WINDOW_SECONDS || signedAt > now + WINDOW_SECONDS) {
            return Result.TIMESTAMP_OUTSIDE_WINDOW;
        }
        if (signature == null || !signature.matches("v1=[0-9a-fA-F]{64}")) {
            return Result.INVALID_SIGNATURE;
        }

        byte[] supplied = HexFormat.of().parseHex(signature.substring(3));
        return MessageDigest.isEqual(sign(timestamp, body), supplied) ? Result.VALID : Result.INVALID_SIGNATURE;
    }

    private byte[] sign(String timestamp, byte[] body) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret, ALGORITHM));
            mac.update(timestamp.getBytes(StandardCharsets.US_ASCII));
            mac.update((byte) '.');
            return mac.doFinal(body);
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("Demo signature verification is unavailable.", failure);
        }
    }

    public enum Result {
        VALID,
        INVALID_TIMESTAMP,
        TIMESTAMP_OUTSIDE_WINDOW,
        INVALID_SIGNATURE,
        SECRET_UNAVAILABLE
    }
}
