package com.bms.inventory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class SeatInventoryApplication {
    public static void main(String[] args) {
        SpringApplication.run(SeatInventoryApplication.class, args);
    }
}
