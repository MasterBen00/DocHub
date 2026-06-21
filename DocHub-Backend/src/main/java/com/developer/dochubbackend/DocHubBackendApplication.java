package com.developer.dochubbackend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class DocHubBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(DocHubBackendApplication.class, args);
    }

}
