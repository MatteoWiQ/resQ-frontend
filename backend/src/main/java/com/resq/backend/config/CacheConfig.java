package com.resq.backend.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * ST-03: cache selectiva en memoria.
 *
 * Solo se cachean datos publicos (organizaciones verificadas) o agregados del
 * administrador (metricas). Nunca datos de un usuario concreto: contacto,
 * notificaciones, chat, su organizacion o sus reportes.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String ORGANIZACIONES_VERIFICADAS = "organizacionesVerificadas";
    public static final String METRICAS = "metricas";

    /** Cambian poco; ademas se invalidan al registrar o editar una organizacion. */
    public static final Duration TTL_ORGANIZACIONES = Duration.ofMinutes(10);

    /** Cambian con cada login o registro: solo expiran por tiempo. */
    public static final Duration TTL_METRICAS = Duration.ofMinutes(5);

    @Bean
    public CacheManager cacheManager(ObjectProvider<Ticker> ticker) {
        // En los tests se puede inyectar un reloj falso para probar la expiracion.
        Ticker reloj = ticker.getIfAvailable(Ticker::systemTicker);

        CaffeineCacheManager manager = new CaffeineCacheManager();
        manager.registerCustomCache(ORGANIZACIONES_VERIFICADAS, Caffeine.newBuilder()
                .expireAfterWrite(TTL_ORGANIZACIONES)
                .maximumSize(10)
                .ticker(reloj)
                .build());
        manager.registerCustomCache(METRICAS, Caffeine.newBuilder()
                .expireAfterWrite(TTL_METRICAS)
                .maximumSize(50)
                .ticker(reloj)
                .build());
        return manager;
    }
}