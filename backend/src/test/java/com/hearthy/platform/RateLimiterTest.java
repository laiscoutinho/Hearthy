package com.hearthy.platform;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

	/** Relógio de teste que avança só quando o teste manda. */
	static final class MutableClock extends Clock {
		private Instant now = Instant.parse("2026-01-01T00:00:00Z");

		void advance(Duration d) {
			now = now.plus(d);
		}

		@Override
		public ZoneOffset getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(java.time.ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return now;
		}
	}

	@Test
	void allowsUpToTheLimitThenBlocks() {
		RateLimiter limiter = new RateLimiter(new MutableClock());
		for (int i = 0; i < 3; i++) {
			limiter.check("k", 3, Duration.ofMinutes(1));
		}
		assertThatThrownBy(() -> limiter.check("k", 3, Duration.ofMinutes(1)))
				.isInstanceOf(ApiException.class)
				.hasFieldOrPropertyWithValue("code", "RATE_LIMITED");
	}

	@Test
	void windowResetsAfterItsDuration() {
		MutableClock clock = new MutableClock();
		RateLimiter limiter = new RateLimiter(clock);
		limiter.check("k", 1, Duration.ofMinutes(1));
		assertThatThrownBy(() -> limiter.check("k", 1, Duration.ofMinutes(1)))
				.isInstanceOf(ApiException.class);
		clock.advance(Duration.ofMinutes(1));
		assertThatCode(() -> limiter.check("k", 1, Duration.ofMinutes(1))).doesNotThrowAnyException();
	}

	@Test
	void keysAreIndependent() {
		RateLimiter limiter = new RateLimiter(new MutableClock());
		limiter.check("a", 1, Duration.ofMinutes(1));
		assertThatCode(() -> limiter.check("b", 1, Duration.ofMinutes(1))).doesNotThrowAnyException();
	}
}
