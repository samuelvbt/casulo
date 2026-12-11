package dev.samuelvbt.casulo.shared.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * O relógio vira um bean para que as regras com prazo (expiração de token e convite)
 * possam ser testadas com um relógio fixo, sem depender da hora real.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
