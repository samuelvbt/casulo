package dev.samuelvbt.casulo.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.samuelvbt.casulo.identity.domain.PublicCodeGenerator;
import dev.samuelvbt.casulo.identity.domain.UserRepository;
import org.junit.jupiter.api.Test;

/**
 * Teste unitário com Mockito: o repositório é um dublê, então o teste não precisa de banco.
 * Controlamos a resposta dele para simular colisão de códigos.
 */
class PublicCodeGeneratorTest {

    private final UserRepository users = mock(UserRepository.class);
    private final PublicCodeGenerator generator = new PublicCodeGenerator(users);

    @Test
    void generatesSixCharactersWithoutAmbiguousOnes() {
        when(users.existsByPublicCode(anyString())).thenReturn(false);

        String code = generator.generateUnique();

        assertThat(code).hasSize(6).matches("[A-HJKMNP-Z2-9]{6}");
    }

    @Test
    void triesAgainWhenTheCodeIsAlreadyTaken() {
        when(users.existsByPublicCode(anyString())).thenReturn(true, true, false);

        generator.generateUnique();

        verify(users, times(3)).existsByPublicCode(anyString());
    }
}
