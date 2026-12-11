package dev.samuelvbt.casulo.shared;

import static org.assertj.core.api.Assertions.assertThat;

import dev.samuelvbt.casulo.shared.id.UuidV7;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Teste unitário: nenhuma dependência externa, só a classe sob teste. */
class UuidV7Test {

    @Test
    void generatesVersion7WithRfcVariant() {
        UUID uuid = UuidV7.generate();

        assertThat(uuid.version()).isEqualTo(7);
        assertThat(uuid.variant()).isEqualTo(2);
    }

    @Test
    void embedsTheCurrentTimestamp() {
        long before = System.currentTimeMillis();
        UUID uuid = UuidV7.generate();
        long after = System.currentTimeMillis();

        assertThat(UuidV7.timestampMillisOf(uuid)).isBetween(before, after);
    }

    @Test
    void laterIdsSortAfterEarlierOnes() throws InterruptedException {
        UUID first = UuidV7.generate();
        Thread.sleep(2);
        UUID second = UuidV7.generate();

        assertThat(second).isGreaterThan(first);
    }

    @Test
    void doesNotRepeat() {
        Set<UUID> generated = new HashSet<>();
        for (int i = 0; i < 10_000; i++) {
            generated.add(UuidV7.generate());
        }

        assertThat(generated).hasSize(10_000);
    }
}
