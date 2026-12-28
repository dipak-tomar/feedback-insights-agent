package dev.dipak.feedback;

import dev.dipak.feedback.config.JwtProperties;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtPropertiesTest {
    @Test
    void blankOrShortSecretsAreRejectedSoTheAppCannotStartWithoutOne() {
        assertThatThrownBy(() -> new JwtProperties("", Duration.ofHours(1))).hasMessageContaining("APP_JWT_SECRET");
        assertThatThrownBy(() -> new JwtProperties(null, null)).hasMessageContaining("APP_JWT_SECRET");
        assertThatThrownBy(() -> new JwtProperties("too-short", null)).hasMessageContaining("32 bytes");
    }

    @Test
    void aLongEnoughSecretIsAccepted() {
        assertThat(new JwtProperties("0123456789abcdef0123456789abcdef", null).ttl()).isEqualTo(Duration.ofHours(1));
    }
}
