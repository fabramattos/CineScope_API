package br.com.cinescope.api.infra.configuration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
@ConditionalOnExpression("!'none'.equalsIgnoreCase('${spring.cache.type:redis}')")
public class CachingConfig {
}
