package com.medical.health.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Caching for the dashboards.
 *
 * <p>Dashboards run roughly a dozen aggregations each and are polled continuously by every open
 * browser tab, so they are the one place in this system where caching clearly pays. A short TTL is
 * the point: figures may lag by up to the TTL, which is acceptable for an overview screen and is
 * why the response carries {@code generatedAt}.</p>
 *
 * <p>Caffeine rather than Redis, despite Redis being in the target stack. An in-process cache adds
 * no infrastructure to run or fail, and the cached values are cheap to recompute per instance. The
 * trade-off is that each application instance keeps its own copy, so two instances can briefly show
 * figures that differ by up to the TTL. Once dashboards need to be consistent across instances, or
 * the cache grows expensive enough to be worth sharing, swap this bean for
 * {@code RedisCacheManager} — nothing outside this class refers to Caffeine.</p>
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String DASHBOARD_CACHE = "dashboard";

    private static final Duration DASHBOARD_TTL = Duration.ofSeconds(60);
    private static final int MAX_ENTRIES = 500;

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager(DASHBOARD_CACHE);
        cacheManager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(DASHBOARD_TTL)
                .maximumSize(MAX_ENTRIES));
        return cacheManager;
    }
}
