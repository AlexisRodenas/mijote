package io.github.alexisrodenas.mijote;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MijoteApplication {

    public static void main(String[] args) {
        SpringApplication.run(MijoteApplication.class, args);
    }
}
