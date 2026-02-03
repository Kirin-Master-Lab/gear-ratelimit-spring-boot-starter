package com.gear.ratelimit.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Data
@RefreshScope
@ConfigurationProperties(prefix = "gear.ratelimit")
public class RateLimitProperties {
    private boolean enabled = true;
    private List<String> whiteList;
    private Map<String, Rule> rules;

    @Data
    public static class Rule {
        private Integer time;
        private Integer count;
    }
}
