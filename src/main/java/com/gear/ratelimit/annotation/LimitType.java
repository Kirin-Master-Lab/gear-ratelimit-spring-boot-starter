package com.gear.ratelimit.annotation;

public enum LimitType {

    /**
     * 默认策略：按方法名限流
     */
    DEFAULT,
    /**
     * 根据请求者 IP 地址限流
     */
    IP
}
