package com.minisuper.Super.config;

import com.minisuper.Super.service.DatabaseSeederService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DatabaseInitializer implements ApplicationRunner {
    private final DatabaseSeederService seeder;

    public DatabaseInitializer(DatabaseSeederService seeder) {
        this.seeder = seeder;
    }

    @Override
    public void run(ApplicationArguments args) {
        // Llamada a otro bean para que Spring aplique @Transactional.
        System.out.println("Carga DEMO terminada: " + seeder.ejecutarPobladoMasivo());
    }
}
