-- KEYS[1]: 资源的唯一标识 (如 ratelimit:UserController:getUser)
-- ARGV[1]: 当前请求的毫秒时间戳 (由 Java 传入，保证多节点基准一致)
-- ARGV[2]: 统计窗口的大小 (毫秒，如 60000 代表 1 分钟)
-- ARGV[3]: 窗口内允许的最大请求数

local key = KEYS[1]
local now = tonumber(ARGV[1])
local window_size = tonumber(ARGV[2])
local max_count = tonumber(ARGV[3])

-- 窗口起始时间点 = 当前时间 - 窗口长度
local window_start = now - window_size

-- [严谨处理 1]: 移除 ZSet 中所有 score (时间戳) 小于 window_start 的旧记录
-- 这保证了我们统计的永远是“当前这一刻往前推一个窗口长度”内的流量
redis.call('zremrangebyscore', key, 0, window_start)

-- [严谨处理 2]: 统计当前 ZSet 中的成员总数
local current_count = redis.call('zcard', key)

-- [逻辑判断]: 如果当前数量未达到阈值，则放行并记录
if current_count < max_count then
    -- 使用随机数后缀防止 member 重复（ZSet 中相同 member 会覆盖 score）
    -- 毫秒级并发下，只用时间戳做 member 会导致计数偏小
    redis.call('zadd', key, now, now .. math.random())

    -- 设置 Key 过期时间，比窗口略长 1 秒，确保不占死内存，同时防止边界数据丢失
    redis.call('expire', key, math.ceil(window_size / 1000) + 1)
    return current_count + 1
else
    -- 已超限，不写入，直接返回当前计数值（大于等于 max_count）
    return current_count + 1
end