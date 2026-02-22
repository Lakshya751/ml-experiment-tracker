package com.mltracker.audit;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

/**
 * AOP Aspect for cross-cutting audit concerns.
 *
 * Why AOP instead of logging inside each service method?
 * - Service methods stay focused on business logic only
 * - No repetitive logging boilerplate scattered across the codebase
 * - Audit behavior can be toggled or replaced without touching any service
 * - Adding a new service method automatically gets audit logging for free
 *
 * @Aspect marks this class as an AOP aspect (Spring AOP, not AspectJ)
 * @Around intercepts method calls and wraps execution with custom behavior
 *
 * Spring AOP uses proxy-based interception — it works only on Spring-managed
 * beans and public methods. For bytecode-level interception, use AspectJ weaving.
 */
@Aspect
@Component
@Slf4j
public class AuditAspect {

    /**
     * Pointcut: matches all public methods in any class in the service package.
     * Defining it separately allows reuse across multiple advice methods.
     */
    @Pointcut("execution(* com.mltracker.service.*.*(..))")
    public void serviceLayer() {}

    /**
     * @Around advice: wraps the matched method execution.
     * - Logs method entry with class and method name
     * - Measures execution time
     * - Logs success with duration
     * - Logs failures with error details, then re-throws to preserve normal error handling
     */
    @Around("serviceLayer()")
    public Object auditServiceCall(ProceedingJoinPoint joinPoint) throws Throwable {
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        long startTime = System.currentTimeMillis();

        log.info("[AUDIT] ► {}.{}() — invoked", className, methodName);

        try {
            Object result = joinPoint.proceed(); // Execute the actual method
            long duration = System.currentTimeMillis() - startTime;

            log.info("[AUDIT] ✔ {}.{}() — completed in {}ms", className, methodName, duration);
            return result;

        } catch (Exception ex) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("[AUDIT] ✘ {}.{}() — failed after {}ms | Error: {}",
                    className, methodName, duration, ex.getMessage());

            // Re-throw the exception — aspect must not swallow it
            throw ex;
        }
    }
}
