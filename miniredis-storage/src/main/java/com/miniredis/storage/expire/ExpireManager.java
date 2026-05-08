package com.miniredis.storage.expire;

import com.miniredis.storage.engine.Database;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Key过期管理器 - 实现惰性删除 + 定时删除。
 *
 * Redis过期删除策略详解：
 *
 * 1. 惰性删除(Lazy Expiration)：
 *    - 不主动检查key是否过期
 *    - 只在访问key时才检查，过期则删除
 *    - 优点：CPU友好，只在必要时工作
 *    - 缺点：内存不友好，大量过期key可能长期占用内存
 *
 * 2. 定期删除(Active Expiration)：
 *    - 每隔一段时间，随机抽取一定数量的key检查
 *    - 如果超过25%的key过期，继续重复这个过程
 *    - 使用"自适应"策略：过期比例越高，扫描越积极
 *
 * 为什么Redis不实时删除？
 * - 如果有100万个key同时过期，瞬间需要删除100万个key
 * - 这会导致Redis阻塞数秒，严重影响性能
 * - "定期删除 + 惰性删除"是时间和空间的折中
 *
 * 本实现：
 * - 使用ConcurrentHashMap存储过期时间（毫秒精度）
 * - 后台定时线程执行定期删除
 * - 访问时执行惰性删除
 */
public class ExpireManager {

    /** key -> 过期时间（Unix毫秒时间戳） */
    private final Map<String, Long> expires;

    /** 定时删除的调度器 */
    private final ScheduledExecutorService scheduler;

    /** 是否正在运行 */
    private final AtomicBoolean running;

    /** 定时删除的频率（毫秒） */
    private static final long ACTIVE_EXPIRE_INTERVAL = 100; // 100ms

    /** 每次定时删除检查的最大key数 */
    private static final int ACTIVE_EXPIRE_SAMPLE_SIZE = 20;

    /** 过期比例阈值：如果样本中超过25%过期则继续 */
    private static final double ACTIVE_EXPIRE_THRESHOLD = 0.25;

    public ExpireManager() {
        this.expires = new ConcurrentHashMap<>();
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "miniredis-expire");
            t.setDaemon(true);
            return t;
        });
        this.running = new AtomicBoolean(true);
    }

    /**
     * 启动定时删除任务
     */
    public void start(Database database) {
        scheduler.scheduleAtFixedRate(
                () -> activeExpireCycle(database),
                ACTIVE_EXPIRE_INTERVAL,
                ACTIVE_EXPIRE_INTERVAL,
                TimeUnit.MILLISECONDS
        );
    }

    /**
     * 停止定时删除
     */
    public void shutdown() {
        running.set(false);
        scheduler.shutdown();
    }

    /**
     * 设置key的过期时间
     *
     * @param key        键名
     * @param expireAtMs 过期时间（Unix毫秒时间戳）
     */
    public void setExpire(String key, long expireAtMs) {
        expires.put(key, expireAtMs);
    }

    /**
     * 移除key的过期时间
     *
     * @return true=移除成功, false=key没有过期时间
     */
    public boolean removeExpire(String key) {
        return expires.remove(key) != null;
    }

    /**
     * 获取key的剩余存活时间（毫秒）
     *
     * @return -1=永不过期, -2=已过期或不存在, 其他=剩余毫秒数
     */
    public long getTtl(String key) {
        Long expireAt = expires.get(key);
        if (expireAt == null) return -1; // 永不过期
        long ttl = expireAt - System.currentTimeMillis();
        return ttl > 0 ? ttl : -2;
    }

    /**
     * 检查key是否已过期（惰性删除的核心）
     *
     * 注意：只检查不删除，删除由调用方负责。
     * 这样设计是因为调用方可能还需要处理清理逻辑。
     */
    public boolean isExpired(String key) {
        Long expireAt = expires.get(key);
        if (expireAt == null) return false; // 没有设置过期时间
        return System.currentTimeMillis() >= expireAt;
    }

    /**
     * 定期删除（Active Expiration Cycle）
     *
     * 算法：
     * 1. 随机抽取sampleSize个带过期时间的key
     * 2. 删除其中已过期的key
     * 3. 如果过期比例超过阈值，重复步骤1
     * 4. 限制单次执行时间，避免阻塞
     */
    public void deleteExpiredKeys(Database database) {
        if (expires.isEmpty()) return;

        long start = System.currentTimeMillis();
        int expired;

        do {
            expired = 0;

            // 随机采样
            List<String> sampleKeys = randomSample(ACTIVE_EXPIRE_SAMPLE_SIZE);

            for (String key : sampleKeys) {
                if (isExpired(key)) {
                    database.delete(key);
                    expired++;
                }
            }

            // 如果过期比例低于阈值，停止
        } while (expired > ACTIVE_EXPIRE_THRESHOLD * ACTIVE_EXPIRE_SAMPLE_SIZE
                && System.currentTimeMillis() - start < 1); // 最多1ms
    }

    /**
     * 清空所有过期信息
     */
    public void clear() {
        expires.clear();
    }

    /**
     * 获取带过期时间的key数量
     */
    public int size() {
        return expires.size();
    }

    /**
     * 获取所有过期信息（用于持久化）
     */
    public Map<String, Long> getAllExpires() {
        return Collections.unmodifiableMap(expires);
    }

    /**
     * 从快照恢复过期信息
     */
    public void loadExpires(Map<String, Long> expireData) {
        expires.clear();
        if (expireData != null) {
            expires.putAll(expireData);
        }
    }

    /**
     * 随机采样指定数量的带过期时间的key
     */
    private List<String> randomSample(int count) {
        List<String> allKeys = new ArrayList<>(expires.keySet());
        if (allKeys.size() <= count) {
            return allKeys;
        }
        Collections.shuffle(allKeys);
        return allKeys.subList(0, count);
    }

    /**
     * 定期删除的核心实现（由调度器调用）
     */
    private void activeExpireCycle(Database database) {
        if (!running.get()) return;
        try {
            deleteExpiredKeys(database);
        } catch (Exception e) {
            // 定时删除异常不应影响主流程
        }
    }
}
