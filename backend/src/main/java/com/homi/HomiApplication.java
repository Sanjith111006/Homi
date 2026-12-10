package com.homi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the HOMI modular monolith (ARCHITECTURE.md §1). */
@SpringBootApplication
public class HomiApplication {

    public static void main(String[] args) {
        SpringApplication.run(HomiApplication.class, args);
    }
}
