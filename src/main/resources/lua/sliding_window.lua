-- 滑动窗口限流
-- KEYS[1] 限流 key，例如 rate:sign:u55
-- ARGV[1] 窗口内允许的次数
-- ARGV[2] 窗口长度（毫秒）
-- ARGV[3] 当前时间戳（毫秒）
-- ARGV[4] 本次请求的唯一标识，作为 ZSET 的 member
--
-- 返回值：1 放行，0 拒绝
--
-- 思路：把窗口内每次请求的时间戳记进一个有序集合，
-- 先把窗口外的旧记录删掉，再看集合里还剩几条。
-- 整个脚本在 Redis 里原子执行，中间不会被其他请求插入。

local key = KEYS[1]
local limit = tonumber(ARGV[1])
local window = tonumber(ARGV[2])
local now = tonumber(ARGV[3])
local member = ARGV[4]

-- 1. 踢掉窗口外的历史请求
redis.call('ZREMRANGEBYSCORE', key, 0, now - window)

-- 2. 窗口内还剩多少条
local count = redis.call('ZCARD', key)
if count >= limit then
    -- 超限：顺手刷新过期时间，保证 key 迟早会被回收
    redis.call('PEXPIRE', key, window)
    return 0
end

-- 3. 记下这次请求
redis.call('ZADD', key, now, member)
redis.call('PEXPIRE', key, window)
return 1
