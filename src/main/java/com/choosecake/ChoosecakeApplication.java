package com.choosecake;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ChoosecakeApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChoosecakeApplication.class, args);
    }
}
