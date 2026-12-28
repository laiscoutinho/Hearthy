package com.hearthy.identity.internal;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "hearthy.auth")
public record IdentityProperties(
		Duration accessTtl,
		Duration refreshTtl,
		int maxSessions,
		int maxFailedLogins,
		Duration lockDuration,
		Duration verificationTtl) {
}
