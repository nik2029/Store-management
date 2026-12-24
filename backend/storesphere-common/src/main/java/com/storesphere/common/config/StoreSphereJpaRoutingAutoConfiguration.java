package com.storesphere.common.config;

import com.storesphere.common.persistence.routing.DataSourceRoutingAspect;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registers the PostgreSQL Primary/Read-Replica routing aspect when JPA/JDBC and AOP are present.
 */
@AutoConfiguration
@ConditionalOnClass({Aspect.class, AbstractRoutingDataSource.class, Transactional.class})
public class StoreSphereJpaRoutingAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public DataSourceRoutingAspect dataSourceRoutingAspect() {
        return new DataSourceRoutingAspect();
    }
}
