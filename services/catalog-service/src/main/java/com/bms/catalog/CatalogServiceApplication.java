package com.bms.catalog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.kafka.annotation.EnableKafka;

@EnableKafka
@EnableCaching
@EnableScheduling
@SpringBootApplication
public class CatalogServiceApplication {
    public static void main(String[] args) { SpringApplication.run(CatalogServiceApplication.class, args); }
}
