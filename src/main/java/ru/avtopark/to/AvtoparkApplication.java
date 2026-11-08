package ru.avtopark.to;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AvtoparkApplication {

    public static void main(String[] args) {
        SpringApplication.run(AvtoparkApplication.class, args);
    }
}
