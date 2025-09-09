package com.template.core.aspect;

import com.template.core.annotation.RateLimited;
import com.template.core.exception.RateLimitExceededException;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.Refill;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.util.function.Supplier;

@Slf4j
@Aspect
@Component
@Order(1)
@RequiredArgsConstructor
public class RateLimitAspect {

    private final ProxyManager<String> proxyManager;
    private final ExpressionParser parser = new SpelExpressionParser();

    @Around("@annotation(rateLimited)")
    public Object rateLimit(ProceedingJoinPoint joinPoint, RateLimited rateLimited) throws Throwable {
        String key = resolveKey(joinPoint, rateLimited);
        Bucket bucket = resolveBucket(key, rateLimited);

        if (bucket.tryConsume(1)) {
            return joinPoint.proceed();
        } else {
            long waitTime = bucket.estimateAbilityToConsume(1).getRoundedSecondsToWait();
            throw new RateLimitExceededException(rateLimited.message(), getEndpoint(), waitTime);
        }
    }

    private String resolveKey(ProceedingJoinPoint joinPoint, RateLimited rateLimited) {
        String baseKey = "";
        
        if (!rateLimited.key().isEmpty()) {
            StandardEvaluationContext context = new StandardEvaluationContext();
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            String[] parameterNames = signature.getParameterNames();
            Object[] args = joinPoint.getArgs();
            
            for (int i = 0; i < parameterNames.length; i++) {
                context.setVariable(parameterNames[i], args[i]);
            }
            
            baseKey = parser.parseExpression(rateLimited.key())
                    .getValue(context, String.class);
        } else if (rateLimited.perUser()) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated()) {
                baseKey = auth.getName();
            } else {
                baseKey = getClientIP();
            }
        } else {
            baseKey = getEndpoint();
        }
        
        return "rate_limit:" + baseKey;
    }

    private Bucket resolveBucket(String key, RateLimited rateLimited) {
        Supplier<BucketConfiguration> configSupplier = () -> {
            Duration refillDuration = Duration.of(rateLimited.window(), 
                    rateLimited.timeUnit().toChronoUnit());
            
            Bandwidth limit = Bandwidth.classic(
                    rateLimited.value(),
                    Refill.intervally(rateLimited.value(), refillDuration)
            );
            
            return BucketConfiguration.builder()
                    .addLimit(limit)
                    .build();
        };

        return proxyManager.builder()
                .build(key, configSupplier);
    }

    private String getClientIP() {
        ServletRequestAttributes attributes = 
                (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = attributes.getRequest();
        
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        
        String xRealIP = request.getHeader("X-Real-IP");
        if (xRealIP != null && !xRealIP.isEmpty()) {
            return xRealIP;
        }
        
        return request.getRemoteAddr();
    }

    private String getEndpoint() {
        ServletRequestAttributes attributes = 
                (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = attributes.getRequest();
        return request.getMethod() + ":" + request.getRequestURI();
    }
}