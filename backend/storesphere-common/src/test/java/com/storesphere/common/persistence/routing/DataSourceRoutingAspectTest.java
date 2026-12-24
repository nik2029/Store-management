package com.storesphere.common.persistence.routing;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DataSourceRoutingAspectTest {

    @AfterEach
    void cleanup() {
        DataSourceContextHolder.clear();
    }

    @Test
    void routesReadOnlyTransactionsToReplicaAndWriteToPrimary() {
        SampleService proxy = createProxiedService();

        assertThat(DataSourceContextHolder.current()).isEqualTo(DataSourceType.PRIMARY);
        assertThat(proxy.readCatalog()).isEqualTo(DataSourceType.REPLICA);
        assertThat(proxy.writeOrder()).isEqualTo(DataSourceType.PRIMARY);
        assertThat(proxy.explicitReplica()).isEqualTo(DataSourceType.REPLICA);
        assertThat(DataSourceContextHolder.current()).isEqualTo(DataSourceType.PRIMARY);
    }

    @Test
    void primaryConnectionOverridesReadOnlyAnnotationAndCleansUpOnException() {
        SampleService proxy = createProxiedService();

        assertThat(proxy.forcePrimaryReadAfterWrite()).isEqualTo(DataSourceType.PRIMARY);
        assertThatThrownBy(proxy::throwingReadOnly).isInstanceOf(IllegalStateException.class);
        assertThat(DataSourceContextHolder.current()).isEqualTo(DataSourceType.PRIMARY);
    }

    private SampleService createProxiedService() {
        AspectJProxyFactory factory = new AspectJProxyFactory(new SampleService());
        factory.addAspect(new DataSourceRoutingAspect());
        return factory.getProxy();
    }

    static class SampleService {
        @Transactional(readOnly = true)
        public DataSourceType readCatalog() {
            return DataSourceContextHolder.current();
        }

        @Transactional
        public DataSourceType writeOrder() {
            return DataSourceContextHolder.current();
        }

        @ReadOnlyConnection
        public DataSourceType explicitReplica() {
            return DataSourceContextHolder.current();
        }

        @PrimaryConnection
        @Transactional(readOnly = true)
        public DataSourceType forcePrimaryReadAfterWrite() {
            return DataSourceContextHolder.current();
        }

        @Transactional(readOnly = true)
        public void throwingReadOnly() {
            assertThat(DataSourceContextHolder.current()).isEqualTo(DataSourceType.REPLICA);
            throw new IllegalStateException("simulated failure");
        }
    }
}
