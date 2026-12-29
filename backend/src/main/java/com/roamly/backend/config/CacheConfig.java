package com.roamly.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    private static final Logger logger =
            LoggerFactory.getLogger(CacheConfig.class);

    @Override
    public CacheErrorHandler errorHandler() {

        return new CacheErrorHandler() {

            @Override
            public void handleCacheGetError(
                    RuntimeException exception,
                    Cache cache,
                    Object key) {

                logger.warn(
                        "Cache read failed. Falling back to database. Cache: {}, Key: {}",
                        cache.getName(),
                        key,
                        exception);
            }

            @Override
            public void handleCachePutError(
                    RuntimeException exception,
                    Cache cache,
                    Object key,
                    Object value) {

                logger.warn(
                        "Cache write failed. Cache: {}, Key: {}",
                        cache.getName(),
                        key,
                        exception);
            }

            @Override
            public void handleCacheEvictError(
                    RuntimeException exception,
                    Cache cache,
                    Object key) {

                logger.warn(
                        "Cache eviction failed. Cache: {}, Key: {}",
                        cache.getName(),
                        key,
                        exception);
            }

            @Override
            public void handleCacheClearError(
                    RuntimeException exception,
                    Cache cache) {

                logger.warn(
                        "Cache clear failed. Cache: {}",
                        cache.getName(),
                        exception);
            }
        };
    }
}