package com.smartcourt;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SmartcourtApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartcourtApplication.class, args);
    }

}
