package com.storesphere.common.persistence.routing;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;

/**
 * Executes before Spring's transaction interceptor to bind PRIMARY or REPLICA datasource on the thread.
 */
@Aspect
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class DataSourceRoutingAspect {

    @Around("@annotation(com.storesphere.common.persistence.routing.PrimaryConnection) || " +
            "@within(com.storesphere.common.persistence.routing.PrimaryConnection) || " +
            "@annotation(com.storesphere.common.persistence.routing.ReadOnlyConnection) || " +
            "@within(com.storesphere.common.persistence.routing.ReadOnlyConnection) || " +
            "@annotation(org.springframework.transaction.annotation.Transactional) || " +
            "@within(org.springframework.transaction.annotation.Transactional)")
    public Object routeDataSource(ProceedingJoinPoint joinPoint) throws Throwable {
        DataSourceType target = resolveTargetDataSource(joinPoint);
        DataSourceContextHolder.push(target);
        try {
            return joinPoint.proceed();
        } finally {
            DataSourceContextHolder.pop();
        }
    }

    private DataSourceType resolveTargetDataSource(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        Class<?> targetClass = joinPoint.getTarget() != null
                ? joinPoint.getTarget().getClass()
                : method.getDeclaringClass();

        if (AnnotatedElementUtils.hasAnnotation(method, PrimaryConnection.class)
                || AnnotatedElementUtils.hasAnnotation(targetClass, PrimaryConnection.class)) {
            return DataSourceType.PRIMARY;
        }

        if (AnnotatedElementUtils.hasAnnotation(method, ReadOnlyConnection.class)
                || AnnotatedElementUtils.hasAnnotation(targetClass, ReadOnlyConnection.class)) {
            return DataSourceType.REPLICA;
        }

        Transactional tx = AnnotatedElementUtils.findMergedAnnotation(method, Transactional.class);
        if (tx == null) {
            tx = AnnotatedElementUtils.findMergedAnnotation(targetClass, Transactional.class);
        }
        if (tx != null && tx.readOnly()) {
            return DataSourceType.REPLICA;
        }

        return DataSourceType.PRIMARY;
    }
}
