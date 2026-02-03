package com.gear.ratelimit.annotation;

import java.lang.annotation.*;


@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {
    String key() default "ratelimit:";

    int time() default 60;  // 窗口时长(秒)

    int count() default 10; // 限制次数

    LimitType limitType() default LimitType.DEFAULT;
}