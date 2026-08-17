-- KEYS[1] = 库存key，例如 seckill:stock:1001
-- KEYS[2] = 用户去重key，例如 seckill:user:1001:88
-- ARGV[1] = 去重key的过期时间（秒）
--
-- 为什么用Lua而不是"GET库存 -> Java里判断 -> DECR"：
-- 那种写法在Java里做判断，中间会被其他并发请求插入，
-- 导致库存判断和扣减不是原子操作，会超卖。
-- Redis单线程执行Lua脚本，保证"查库存+判重复+扣库存"这三步是原子的。

-- 1. 判断该用户是否已经抢购成功过（防止重复下单）
if redis.call('EXISTS', KEYS[2]) == 1 then
    return -2  -- 重复下单
end

-- 2. 判断库存key是否存在
if redis.call('EXISTS', KEYS[1]) == 0 then
    return -3  -- 库存未预热/商品不存在
end

-- 3. 判断库存是否充足
local stock = tonumber(redis.call('GET', KEYS[1]))
if stock <= 0 then
    return -1  -- 库存不足
end

-- 4. 扣减库存 + 标记用户已抢购，两步在同一脚本内保证原子性
redis.call('DECR', KEYS[1])
redis.call('SETEX', KEYS[2], ARGV[1], '1')

return stock - 1  -- 返回扣减后剩余库存
