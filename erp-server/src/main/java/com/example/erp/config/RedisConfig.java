package com.example.erp.config;

import com.example.erp.dashboard.vo.DashboardSummaryVO;
import com.example.erp.dashboard.vo.DashboardTrendPointVO;
import com.example.erp.dashboard.vo.ProductSalesRatioVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Configuration
@ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
public class RedisConfig {
    @Bean
    RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory, ObjectMapper objectMapper) {
        GenericJackson2JsonRedisSerializer serializer = serializer(objectMapper);
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory); template.setKeySerializer(new StringRedisSerializer()); template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(serializer); template.setHashValueSerializer(serializer); return template;
    }

    @Bean
    CacheManager cacheManager(RedisConnectionFactory factory, ObjectMapper objectMapper) {
        RedisCacheConfiguration configuration = RedisCacheConfiguration.defaultCacheConfig().entryTtl(Duration.ofMinutes(5)).disableCachingNullValues()
            .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
            .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer(objectMapper)));
        ObjectMapper mapper = objectMapper.copy();
        Map<String, RedisCacheConfiguration> dashboardCaches = Map.of(
            "dashboard-summary", typedConfiguration(configuration, new Jackson2JsonRedisSerializer<>(mapper, DashboardSummaryVO.class)),
            "dashboard-sales-trend", typedConfiguration(configuration, new Jackson2JsonRedisSerializer<>(
                mapper, mapper.getTypeFactory().constructCollectionType(List.class, DashboardTrendPointVO.class))),
            "dashboard-product-ratio", typedConfiguration(configuration, new Jackson2JsonRedisSerializer<>(
                mapper, mapper.getTypeFactory().constructCollectionType(List.class, ProductSalesRatioVO.class)))
        );
        return RedisCacheManager.builder(factory)
            .cacheDefaults(configuration)
            .withInitialCacheConfigurations(dashboardCaches)
            .build();
    }

    private GenericJackson2JsonRedisSerializer serializer(ObjectMapper objectMapper) {
        return GenericJackson2JsonRedisSerializer.builder()
            .objectMapper(objectMapper.copy())
            .defaultTyping(true)
            .build();
    }

    private RedisCacheConfiguration typedConfiguration(
        RedisCacheConfiguration configuration,
        RedisSerializer<?> serializer
    ) {
        return configuration.serializeValuesWith(
            RedisSerializationContext.SerializationPair.fromSerializer(serializer)
        );
    }
}
