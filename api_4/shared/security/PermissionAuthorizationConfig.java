package com.hrm.api.shared.security;

import java.util.Arrays;
import java.util.function.Supplier;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.aop.Advisor;
import org.springframework.aop.support.AopUtils;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.method.AuthorizationInterceptorsOrder;
import org.springframework.security.authorization.method.AuthorizationManagerBeforeMethodInterceptor;
import org.springframework.security.core.Authentication;

/** Registers the method interceptor that enforces {@link RequiresPermission}. */
@Configuration
public class PermissionAuthorizationConfig {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    static Advisor requiresPermissionAuthorizationAdvisor() {
        AuthorizationManagerBeforeMethodInterceptor interceptor = new AuthorizationManagerBeforeMethodInterceptor(
            new AnnotationMatchingPointcut(null, RequiresPermission.class, true), new RequiresPermissionManager());
        interceptor.setOrder(AuthorizationInterceptorsOrder.PRE_AUTHORIZE.getOrder() + 1);
        return interceptor;
    }

    static final class RequiresPermissionManager implements AuthorizationManager<MethodInvocation> {

        @Override
        public AuthorizationDecision authorize(Supplier<? extends Authentication> authentication, MethodInvocation invocation) {
            RequiresPermission rule = AnnotatedElementUtils.findMergedAnnotation(invocation.getMethod(), RequiresPermission.class);
            if (rule == null && invocation.getThis() != null) {
                rule = AnnotatedElementUtils.findMergedAnnotation(AopUtils.getTargetClass(invocation.getThis()), RequiresPermission.class);
            }
            boolean granted = rule != null && Arrays.stream(rule.value()).anyMatch(CurrentUser::hasPermission);
            return new AuthorizationDecision(granted);
        }
    }
}
