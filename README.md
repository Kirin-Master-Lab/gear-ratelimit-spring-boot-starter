# gear-ratelimit-spring-boot-starter
限流组件

# Gear 基础组件配置
gear:
  ratelimit:
    # 全局开关：可以在不发布代码的情况下紧急关闭限流功能
    enabled: true

    # 全局白名单：这些 IP 将完全绕过限流检查（通常放行内部监控、网关或 VIP 地址）
    whiteList:
      - 127.0.0.1
      - 192.168.1.100
      - 10.0.0.50

    # 动态限流规则详情：Key 必须对应代码中 @RateLimit(key = "...") 的值
    rules:
      # 登录接口：设置严格一点，防止撞库攻击
      "login_limit:":
        time: 60
        count: 5

      # 订单下单：设置正常业务阈值
      "order_create:":
        time: 10
        count: 50

      # 搜索接口：允许较高的频率
      "search_limit:":
        time: 1
        count: 20
