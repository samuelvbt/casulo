package dev.samuelvbt.casulo.shared;

import static org.assertj.core.api.Assertions.assertThat;

import dev.samuelvbt.casulo.shared.security.SecureTokens;
import org.junit.jupiter.api.Test;

class SecureTokensTest {

    @Test
    void newTokensAreUrlSafeAndUnique() {
        String first = SecureTokens.newToken();
        String second = SecureTokens.newToken();

        assertThat(first).matches("[A-Za-z0-9_-]{43}");
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void hashIsDeterministicSha256Hex() {
        assertThat(SecureTokens.hash("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
                .isEqualTo(SecureTokens.hash("abc"));
    }
}
