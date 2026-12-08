package com.leagueline;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class LeaguelineBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(LeaguelineBackendApplication.class, args);
    }
}