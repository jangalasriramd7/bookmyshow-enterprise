package com.bms.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.*;
import org.springframework.data.redis.serializer.*;

import java.time.Duration;

@Configuration
public class CacheConfiguration {
    @Bean
    RedisCacheManagerBuilderCustomizer redisCacheManagerBuilderCustomizer(ObjectMapper mapper) {
        GenericJackson2JsonRedisSerializer serializer=new GenericJackson2JsonRedisSerializer(mapper);
        RedisCacheConfiguration defaults=RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofSeconds(60))
            .disableCachingNullValues()
            .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
        return builder -> builder.cacheDefaults(defaults)
            .withCacheConfiguration("movies", defaults.entryTtl(Duration.ofSeconds(45)))
            .withCacheConfiguration("movie", defaults.entryTtl(Duration.ofMinutes(5)))
            .withCacheConfiguration("movie-search", defaults.entryTtl(Duration.ofSeconds(30)))
            .withCacheConfiguration("shows", defaults.entryTtl(Duration.ofSeconds(20)))
            .withCacheConfiguration("city-shows", defaults.entryTtl(Duration.ofSeconds(20)));
    }
}
