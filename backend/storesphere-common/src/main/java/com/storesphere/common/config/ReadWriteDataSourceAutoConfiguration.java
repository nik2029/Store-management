package com.storesphere.common.config;

import com.storesphere.common.persistence.routing.DataSourceType;
import com.storesphere.common.persistence.routing.ReadWriteRoutingDataSource;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;

import javax.sql.DataSource;
import java.util.Map;

/**
 * Configures Primary + Read-Replica Hikari pools wrapped in ReadWriteRoutingDataSource
 * when storesphere.datasource.routing.enabled=true.
 */
@AutoConfiguration
@ConditionalOnClass({HikariDataSource.class, ReadWriteRoutingDataSource.class})
@ConditionalOnProperty(prefix = "storesphere.datasource.routing", name = "enabled", havingValue = "true")
public class ReadWriteDataSourceAutoConfiguration {

    @Bean
    @Primary
    @ConditionalOnMissingBean
    public DataSource routingDataSource(
            @Value("${spring.datasource.url}") String primaryUrl,
            @Value("${storesphere.datasource.replica-url:${spring.datasource.url}}") String replicaUrl,
            @Value("${spring.datasource.username}") String username,
            @Value("${spring.datasource.password}") String password,
            @Value("${spring.datasource.driver-class-name:org.postgresql.Driver}") String driverClass
    ) {
        HikariDataSource primary = buildPool("storesphere-primary", primaryUrl, username, password, driverClass, false);
        HikariDataSource replica = buildPool("storesphere-replica", replicaUrl, username, password, driverClass, true);

        ReadWriteRoutingDataSource routing = new ReadWriteRoutingDataSource();
        routing.setTargetDataSources(Map.of(
                DataSourceType.PRIMARY, primary,
                DataSourceType.REPLICA, replica
        ));
        routing.setDefaultTargetDataSource(primary);
        routing.afterPropertiesSet();

        return new LazyConnectionDataSourceProxy(routing);
    }

    private HikariDataSource buildPool(
            String poolName,
            String url,
            String username,
            String password,
            String driverClass,
            boolean readOnly
    ) {
        HikariConfig cfg = new HikariConfig();
        cfg.setPoolName(poolName);
        cfg.setJdbcUrl(url);
        cfg.setUsername(username);
        cfg.setPassword(password);
        cfg.setDriverClassName(driverClass);
        cfg.setReadOnly(readOnly);
        cfg.setMaximumPoolSize(readOnly ? 20 : 15);
        cfg.setMinimumIdle(2);
        return new HikariDataSource(cfg);
    }
}
