package dev.samuelvbt.casulo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CasuloApplication {

    public static void main(String[] args) {
        SpringApplication.run(CasuloApplication.class, args);
    }
}
