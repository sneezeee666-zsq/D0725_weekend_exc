package com.nuist.exc.util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Component
public class RedisUtil {
    // RedisUtil->RedisTemplate->jedis->原生redis指令

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // ==================== Key（键）操作 ====================

    /**
     * 设置过期时间
     *
     * @param key  键
     * @param time 过期时间（秒），time > 0 才设置
     * @return true=设置成功，false=设置失败
     */
    public boolean expire(String key, long time) {
        if (time > 0) {
            return redisTemplate.expire(key, time, TimeUnit.SECONDS);
        }
        return false;
    }

    /**
     * 获取剩余过期时间
     *
     * @param key 键
     * @return 剩余秒数，-1=永久，-2=Key 不存在
     */
    public long getExpire(String key) {
        Long expire = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        return expire;
    }

    /**
     * 判断 Key 是否存在
     */
    public boolean hasKey(String key) {
        return redisTemplate.hasKey(key);
    }

    /**
     * 删除 Key（支持批量）
     *
     * @param keys 可变参数，可以传入多个 Key
     */
    public void delete(String... keys) {
        if (keys != null && keys.length > 0) {
            if (keys.length == 1) {
                redisTemplate.delete(keys[0]);
            } else {
                redisTemplate.delete(Arrays.asList(keys));
            }
        }
    }

    /**
     * 根据通配符模式批量删除 Key
     * 用于清除分页缓存等批量场景
     *
     * @param pattern 通配符模式，如 demo:user:page:*
     */
    public void deleteByPattern(String pattern) {
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    // ==================== String 类型操作 ====================

    /**
     * 设置字符串值（无过期时间）
     */
    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
    }

    /**
     * 设置字符串值并指定过期时间
     *
     * @param key   键
     * @param value 值
     * @param time  过期时间（秒）
     */
    public void set(String key, Object value, long time) {
        redisTemplate.opsForValue().set(key, value, time, TimeUnit.SECONDS);
    }

    /**
     * 获取字符串值
     *
     * @param key 键
     * @return 值，Key 不存在时返回 null
     */
    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    /**
     * 只有 Key 不存在时才设置值（SETNX，分布式锁的基础）
     *
     * @return true=设置成功（拿到锁），false=Key 已存在（没拿到锁）
     */
    public boolean setIfAbsent(String key, Object value, long time) {
        return Boolean.TRUE.equals(
                redisTemplate.opsForValue()
                        .setIfAbsent(key, value, time, TimeUnit.SECONDS));
    }

    /**
     * 原子自增
     *
     * @param key   键
     * @param delta 增加的值（可为负数表示减少）
     * @return 自增后的值
     */
    public long incrBy(String key, long delta) {
        Long result = redisTemplate.opsForValue().increment(key, delta);
        return result != null ? result : 0;
    }

    // ==================== Hash 类型操作 ====================

    /**
     * 向 Hash 中放入单个字段
     */
    public void hSet(String key, String field, Object value) {
        redisTemplate.opsForHash().put(key, field, value);
    }

    /**
     * 获取 Hash 中单个字段的值
     */
    public Object hGet(String key, String field) {
        return redisTemplate.opsForHash().get(key, field);
    }

    /**
     * 获取 Hash 中所有字段和值
     *
     * @return Map<field, value>
     */
    public Map<Object, Object> hGetAll(String key) {
        return redisTemplate.opsForHash().entries(key);
    }

    /**
     * 删除 Hash 中的字段
     */
    public void hDel(String key, Object... fields) {
        redisTemplate.opsForHash().delete(key, fields);
    }

    /**
     * Hash 中数值字段自增
     */
    public long hIncrBy(String key, String field, long delta) {
        return redisTemplate.opsForHash().increment(key, field, delta);
    }

    // ==================== List 类型操作 ====================

    /**
     * 从左边（头部）插入元素
     */
    public void lPush(String key, Object value) {
        redisTemplate.opsForList().leftPush(key, value);
    }

    /**
     * 从右边（尾部）插入元素
     */
    public void rPush(String key, Object value) {
        redisTemplate.opsForList().rightPush(key, value);
    }

    /**
     * 获取 List 指定范围内的元素
     *
     * @param start 起始索引（0 表示第一个）
     * @param end   结束索引（-1 表示最后一个）
     */
    public List<Object> lRange(String key, long start, long end) {
        return redisTemplate.opsForList().range(key, start, end);
    }

    // ==================== Set 类型操作 ====================

    /**
     * 向 Set 中添加元素
     */
    public long sAdd(String key, Object... values) {
        return redisTemplate.opsForSet().add(key, values);
    }

    /**
     * 获取 Set 中所有元素
     */
    public Set<Object> sMembers(String key) {
        return redisTemplate.opsForSet().members(key);
    }

    /**
     * 判断元素是否在 Set 中
     */
    public boolean sIsMember(String key, Object value) {
        return Boolean.TRUE.equals(
                redisTemplate.opsForSet().isMember(key, value));
    }

    /**
     * 获取多个 Set 的交集
     */
    public Set<Object> sIntersect(String key1, String key2) {
        return redisTemplate.opsForSet().intersect(key1, key2);
    }

    // ==================== Sorted Set 类型操作 ====================

    /**
     * 向 ZSet 中添加元素（带分数）
     */
    public void zAdd(String key, Object value, double score) {
        redisTemplate.opsForZSet().add(key, value, score);
    }

    /**
     * 获取 ZSet 指定排名范围的元素（升序，从小到大）
     *
     * @param start 起始排名（0 开始）
     * @param end   结束排名
     */
    public Set<Object> zRange(String key, long start, long end) {
        return redisTemplate.opsForZSet().range(key, start, end);
    }

    /**
     * 获取 ZSet 指定排名范围的元素（降序，从大到小，用于排行榜）
     */
    public Set<Object> zReverseRange(String key, long start, long end) {
        return redisTemplate.opsForZSet().reverseRange(key, start, end);
    }

    /**
     * 获取元素的排名（升序，最小为 0）
     *
     * @return 排名，元素不存在返回 null
     */
    public Long zRank(String key, Object value) {
        return redisTemplate.opsForZSet().rank(key, value);
    }
}