package com.gear.ratelimit.config;


import com.gear.ratelimit.aspect.RateLimitAspect;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

@AutoConfiguration
@ConditionalOnClass({RedisTemplate.class, RateLimitAspect.class})
// [同步修改 1]: 激活属性配置类，使其能够被 Spring 管理并绑定 Nacos 里的值
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimitAutoConfiguration {

    @Bean
    public RedisScript<Long> limitScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("lua/limit.lua"));
        script.setResultType(Long.class);
        return script;
    }

    /**
     * [同步修改 2]: 在构造切面 Bean 时，注入 RateLimitProperties
     */
    @Bean
    public RateLimitAspect rateLimitAspect(
            RedisTemplate<Object, Object> redisTemplate,
            RedisScript<Long> limitScript,
            RateLimitProperties properties) { // 这里 Spring 会自动注入上面 Enable 的 Bean
        return new RateLimitAspect(redisTemplate, limitScript, properties);
    }
}