package io.sourceripple.security;

import io.sourceripple.config.SourceRippleProperties;
import io.sourceripple.exception.ErrorCode;
import io.sourceripple.exception.RateLimitedException;
import io.sourceripple.service.auth.EmailAddresses;
import org.springframework.stereotype.Component;

@Component
public class LoginThrottle {

    private final RateLimiter rateLimiter;
    private final SourceRippleProperties.Limit limit;

    public LoginThrottle(RateLimiter rateLimiter, SourceRippleProperties properties) {
        this.rateLimiter = rateLimiter;
        this.limit = properties.rateLimit().login();
    }

    public void check(String clientAddress, String email) {
        acquire("login:ip:" + clientAddress);
        acquire("login:email:" + EmailAddresses.normalize(email));
    }

    private void acquire(String key) {
        rateLimiter.tryAcquire(key, limit.requests(), limit.window()).ifPresent(wait -> {
            throw new RateLimitedException(ErrorCode.RATE_LIMITED, "Too many login attempts. Try again later.", wait);
        });
    }
}
