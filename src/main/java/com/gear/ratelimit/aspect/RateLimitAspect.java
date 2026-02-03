package com.gear.ratelimit.aspect;

import com.gear.ratelimit.annotation.LimitType;
import com.gear.ratelimit.annotation.RateLimit;
import com.gear.ratelimit.config.RateLimitProperties;
import com.gear.ratelimit.exception.RateLimitException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Objects;

@Aspect
@Slf4j
@RequiredArgsConstructor
public class RateLimitAspect {

    private final RedisTemplate<Object, Object> redisTemplate;
    private final RedisScript<Long> limitScript;
    private final RateLimitProperties properties; // 注入动态配置

    @Before("@annotation(rateLimit)")
    public void doBefore(JoinPoint point, RateLimit rateLimit) {
        if (!properties.isEnabled()) {
            return; // 全局开关关闭
        }

        // 1. 白名单校验 (严谨的高级工程师会先做这个，减少 Redis 压力)
        String clientIp = getClientIp();
        if (properties.getWhiteList() != null && properties.getWhiteList().contains(clientIp)) {
            log.debug("IP: {} 在限流白名单内，直接放行", clientIp);
            return;
        }

        // 2. 确定限流参数 (Nacos 动态配置优先)
        String configKey = rateLimit.key();
        int time = rateLimit.time();
        int count = rateLimit.count();

        if (properties.getRules() != null && properties.getRules().containsKey(configKey)) {
            RateLimitProperties.Rule dynamicRule = properties.getRules().get(configKey);
            time = dynamicRule.getTime();
            count = dynamicRule.getCount();
            log.debug("应用 Nacos 动态限流规则: {} -> {}s/{}次", configKey, time, count);
        }

        // 3. 执行分布式滑动窗口逻辑 (与之前一致)
        String combinedKey = getCombineKey(rateLimit, point, clientIp);
        executeLimit(combinedKey, time, count);
    }

    private void executeLimit(String key, int time, int count) {
        long now = System.currentTimeMillis();
        try {
            Long number = redisTemplate.execute(limitScript, Collections.singletonList(key),
                    now, time * 1000L, count);
            if (number != null && number.intValue() > count) {
                throw new RateLimitException("访问过于频繁，请稍后再试");
            }
        } catch (RateLimitException e) {
            throw e;
        } catch (Exception e) {
            log.error("限流组件异常", e);
        }
    }

    private String getCombineKey(RateLimit rateLimit, JoinPoint point, String ip) {
        // 略... 同之前逻辑，如果是 IP 类型则拼接 IP
        return rateLimit.key() + (rateLimit.limitType() == LimitType.IP ? ip : "global");
    }

    /**
     * 严谨的获取真实客户端 IP。
     * 在 Nginx/CDN 转发环境下，request.getRemoteAddr() 只能拿到代理服务器 IP。
     */
    private String getClientIp() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) return "unknown";
        HttpServletRequest request = attrs.getRequest();

        // 按照负载均衡器常用的 Header 顺序逐一检查
        String[] headers = {"X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP", "WL-Proxy-Client-IP"};
        for (String header : headers) {
            String ip = request.getHeader(header);
            // "unknown" 是某些代理在没有 IP 时填充的占位符
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // X-Forwarded-For 的格式是 IP0, IP1, IP2... 第一个是真实客户端
                return ip.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }
}
