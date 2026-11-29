package io.github.alexisrodenas.mijote.seed;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Inserts the provided ingredients and recipes at start-up (disable with SEED_ENABLED=false). */
@Component
@ConditionalOnProperty(name = "mijote.seed.enabled", havingValue = "true", matchIfMissing = true)
public class SeedRunner implements ApplicationRunner {

    private final SeedData seedData;

    public SeedRunner(SeedData seedData) {
        this.seedData = seedData;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedData.load();
    }
}
