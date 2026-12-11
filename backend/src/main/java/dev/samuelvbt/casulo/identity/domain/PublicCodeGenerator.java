package dev.samuelvbt.casulo.identity.domain;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/**
 * Gera o código público de 6 caracteres. O alfabeto exclui caracteres fáceis de confundir
 * (0/O, 1/I/L), para que o código possa ser ditado ou digitado sem erro.
 */
@Component
public class PublicCodeGenerator {

    static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    static final int LENGTH = 6;
    private static final int MAX_ATTEMPTS = 10;

    private final SecureRandom random = new SecureRandom();
    private final UserRepository users;

    public PublicCodeGenerator(UserRepository users) {
        this.users = users;
    }

    public String generateUnique() {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String candidate = randomCode();
            if (!users.existsByPublicCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Não foi possível gerar um código público único");
    }

    String randomCode() {
        StringBuilder code = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
