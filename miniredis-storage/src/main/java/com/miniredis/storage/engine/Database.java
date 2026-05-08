package com.miniredis.storage.engine;

import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.data.SDS;
import com.miniredis.storage.expire.ExpireManager;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Redis数据库 - 键空间(Key Space)。
 *
 * Redis中每个数据库是一个独立的键空间，所有key-value存储在这里。
 * 本实现对应Redis的redisDb结构。
 *
 * 核心数据结构：
 * - dict: 存储key -> RedisObject的映射（对应Redis的dict）
 * - expires: 存储key -> 过期时间的映射（对应Redis的过期字典）
 *
 * Redis支持16个数据库（db0-db15），默认使用db0。
 * SELECT命令可以在不同数据库间切换。
 *
 * 线程安全：使用ConcurrentHashMap保证基本的线程安全。
 * 完整的Redis是单线程模型，不需要锁。本实现为支持Netty多线程，使用了并发Map。
 */
public class Database {

    /** 数据库编号 */
    private final int id;

    /** 键空间：key -> RedisObject */
    private final Map<String, RedisObject> dict;

    /** 过期管理器 */
    private final ExpireManager expireManager;

    public Database(int id, ExpireManager expireManager) {
        this.id = id;
        this.dict = new ConcurrentHashMap<>();
        this.expireManager = expireManager;
    }

    public int getId() {
        return id;
    }

    // ==================== 基础键操作 ====================

    /**
     * 设置键值对
     */
    public void put(String key, RedisObject value) {
        dict.put(key, value);
    }

    /**
     * 获取键值
     */
    public RedisObject get(String key) {
        // 检查是否过期（惰性删除）
        if (expireManager.isExpired(key)) {
            delete(key);
            return null;
        }
        return dict.get(key);
    }

    /**
     * 删除键（同时删除过期时间）
     */
    public boolean delete(String key) {
        expireManager.removeExpire(key);
        return dict.remove(key) != null;
    }

    /**
     * 批量删除
     */
    public long delete(List<String> keys) {
        long count = 0;
        for (String key : keys) {
            if (delete(key)) count++;
        }
        return count;
    }

    /**
     * 判断键是否存在
     */
    public boolean exists(String key) {
        if (expireManager.isExpired(key)) {
            delete(key);
            return false;
        }
        return dict.containsKey(key);
    }

    /**
     * 查找匹配的key（KEYS pattern）
     * 简化实现：仅支持 * 通配符
     */
    public Set<String> keys(String pattern) {
        // 先清理过期键
        expireManager.deleteExpiredKeys(this);

        if ("*".equals(pattern)) {
            return new LinkedHashSet<>(dict.keySet());
        }

        // 简单的通配符匹配
        String regex = pattern.replace("*", ".*").replace("?", ".");
        return dict.keySet().stream()
                .filter(k -> k.matches(regex))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * 获取数据库大小
     */
    public int size() {
        return dict.size();
    }

    /**
     * 获取所有键（用于持久化等）
     */
    public Set<String> allKeys() {
        return Collections.unmodifiableSet(dict.keySet());
    }

    /**
     * 获取整个键空间（用于序列化）
     */
    public Map<String, RedisObject> getDict() {
        return Collections.unmodifiableMap(dict);
    }

    /**
     * 清空数据库
     */
    public void flush() {
        dict.clear();
        expireManager.clear();
    }

    // ==================== 过期相关 ====================

    /**
     * 设置键的过期时间
     */
    public boolean setExpire(String key, long expireAtMs) {
        if (!dict.containsKey(key)) return false;
        expireManager.setExpire(key, expireAtMs);
        return true;
    }

    /**
     * 获取键的剩余存活时间（毫秒）
     */
    public long getTtl(String key) {
        if (!dict.containsKey(key)) return -2; // key不存在
        return expireManager.getTtl(key);
    }

    /**
     * 移除键的过期时间
     */
    public boolean persist(String key) {
        if (!dict.containsKey(key)) return false;
        return expireManager.removeExpire(key);
    }

    /**
     * 获取过期管理器（用于持久化模块读取过期信息）
     */
    public ExpireManager getExpireManager() {
        return expireManager;
    }

    /**
     * 迭代所有未过期的键值对（用于RDB持久化）
     */
    public Map<String, RedisObject> snapshot() {
        expireManager.deleteExpiredKeys(this);
        Map<String, RedisObject> snapshot = new HashMap<>();
        for (Map.Entry<String, RedisObject> entry : dict.entrySet()) {
            if (!expireManager.isExpired(entry.getKey())) {
                snapshot.put(entry.getKey(), entry.getValue());
            }
        }
        return snapshot;
    }
}
