package dev.samuelvbt.casulo.shared.id;

import java.security.SecureRandom;
import java.util.UUID;

/**
 * Gera UUIDs versão 7 (RFC 9562): os 48 primeiros bits são o instante em milissegundos,
 * o resto é aleatório. Por isso eles nascem em ordem de criação, o que mantém o índice
 * da chave primária compacto, e continuam impossíveis de adivinhar.
 */
public final class UuidV7 {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long VERSION_7 = 0x7L << 12;
    private static final long RFC_4122_VARIANT = 0x8000000000000000L;

    private UuidV7() {
    }

    public static UUID generate() {
        long timestampMillis = System.currentTimeMillis();
        long mostSignificantBits = (timestampMillis << 16) | VERSION_7 | (RANDOM.nextLong() & 0x0FFFL);
        long leastSignificantBits = (RANDOM.nextLong() & 0x3FFFFFFFFFFFFFFFL) | RFC_4122_VARIANT;
        return new UUID(mostSignificantBits, leastSignificantBits);
    }

    public static long timestampMillisOf(UUID uuid) {
        return uuid.getMostSignificantBits() >>> 16;
    }
}
