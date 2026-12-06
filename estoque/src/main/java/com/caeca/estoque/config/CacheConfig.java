package com.caeca.estoque.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;

import java.time.Duration;

/**
 * Cache Redis das tabelas de domínio e das consultas de revendedoras. Os valores são serializados com o serializador JDK
 * padrão do Spring, por isso as entidades/DTOs cacheados implementam {@link java.io.Serializable}.
 *
 * <p>Se o Redis cair, o {@link CacheErrorHandler} só registra o erro e a chamada segue para o banco.</p>
 */
@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    private static final Logger LOGGER = LoggerFactory.getLogger(CacheConfig.class);

    private static final Duration TTL_LONGO = Duration.ofHours(24);
    private static final Duration TTL_PADRAO = Duration.ofHours(1);
    private static final Duration TTL_CURTO = Duration.ofMinutes(10);

    @Bean
    public RedisCacheManagerBuilderCustomizer redisCacheManagerBuilderCustomizer() {
        return builder -> builder
                .cacheDefaults(RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(TTL_PADRAO)
                        .disableCachingNullValues()
                        .prefixCacheNameWith("caeca::"))
                // enums fixos, sem endpoint de escrita
                .withCacheConfiguration(CacheNames.TIPOS_MOVIMENTACAO, comTtl(TTL_LONGO))
                .withCacheConfiguration(CacheNames.STATUS_MALETAS, comTtl(TTL_LONGO))
                // dados de revendedoras mudam com mais frequência (e embutem o endereço)
                .withCacheConfiguration(CacheNames.REVENDEDORAS_LISTAGEM, comTtl(TTL_CURTO))
                .withCacheConfiguration(CacheNames.REVENDEDORA_POR_ID, comTtl(TTL_CURTO));
    }

    private static RedisCacheConfiguration comTtl(Duration ttl) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues()
                .prefixCacheNameWith("caeca::");
    }

    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException e, Cache cache, Object key) {
                LOGGER.warn("[CACHE] Falha ao ler '{}' chave {}: {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCachePutError(RuntimeException e, Cache cache, Object key, Object value) {
                LOGGER.warn("[CACHE] Falha ao gravar '{}' chave {}: {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCacheEvictError(RuntimeException e, Cache cache, Object key) {
                LOGGER.warn("[CACHE] Falha ao invalidar '{}' chave {}: {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCacheClearError(RuntimeException e, Cache cache) {
                LOGGER.warn("[CACHE] Falha ao limpar '{}': {}", cache.getName(), e.getMessage());
            }
        };
    }
}
