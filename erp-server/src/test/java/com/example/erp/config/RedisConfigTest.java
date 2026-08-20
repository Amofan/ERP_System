package com.example.erp.config;

import com.example.erp.dashboard.vo.DashboardSummaryVO;
import com.example.erp.dashboard.vo.DashboardTrendPointVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RedisConfigTest {
    @Test
    void cacheSerializerRoundTripsDashboardSummaryWithConcreteType() {
        RedisCacheManager manager = (RedisCacheManager) new RedisConfig().cacheManager(
            mock(RedisConnectionFactory.class),
            new ObjectMapper()
        );
        manager.afterPropertiesSet();
        manager.getCache("dashboard-summary");

        var serialization = manager.getCacheConfigurations()
            .get("dashboard-summary")
            .getValueSerializationPair();
        var expected = new DashboardSummaryVO(
            new BigDecimal("100.00"), new BigDecimal("80.00"), new BigDecimal("60.00"),
            new BigDecimal("40.00"), new BigDecimal("20.00"), 3,
            new BigDecimal("1.0"), true, new BigDecimal("2.0"), true,
            null, false, null, false, null, false, new BigDecimal("3.0"), true
        );

        Object actual = serialization.read(serialization.write(expected));

        assertThat(actual).isInstanceOf(DashboardSummaryVO.class).isEqualTo(expected);
    }

    @Test
    void cacheSerializerRoundTripsDashboardTrendListWithConcreteElements() {
        RedisCacheManager manager = (RedisCacheManager) new RedisConfig().cacheManager(
            mock(RedisConnectionFactory.class),
            new ObjectMapper()
        );
        manager.afterPropertiesSet();
        manager.getCache("dashboard-sales-trend");

        var serialization = manager.getCacheConfigurations()
            .get("dashboard-sales-trend")
            .getValueSerializationPair();
        var expected = List.of(new DashboardTrendPointVO("2026-08", new BigDecimal("12.50")));

        Object actual = serialization.read(serialization.write(expected));

        assertThat(actual).isInstanceOf(List.class);
        List<?> actualList = (List<?>) actual;
        assertThat(actualList).hasSize(1);
        assertThat(actualList.get(0)).isInstanceOf(DashboardTrendPointVO.class).isEqualTo(expected.get(0));
    }
}
