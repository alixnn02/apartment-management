package com.apartment.service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedDatabase() {
        return args -> {
            // Intentionally empty: zero dummy tenants or bills before deployment
        };
    }
}