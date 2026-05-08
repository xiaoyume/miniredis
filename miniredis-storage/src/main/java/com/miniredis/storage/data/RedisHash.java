package com.miniredis.storage.data;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Redis Hash数据结构 - 渐进式Rehash实现。
 *
 * 核心设计思想：
 * Redis的Hash底层使用dict（字典/哈希表），当负载因子过高时进行扩容。
 * 但Redis是单线程模型，一次性rehash大量KV会阻塞。
 * 因此采用"渐进式rehash"：每次操作时迁移一小部分bucket。
 *
 * 渐进式rehash过程：
 * 1. 分配新table（大小为旧table的2倍）
 * 2. 设置rehashidx = 0，开始rehash
 * 3. 每次CRUD操作时，顺带将ht[0].table[rehashidx]的KV迁移到ht[1]
 * 4. rehashidx++
 * 5. 直到所有bucket迁移完成，释放旧table
 *
 * 负载因子 = used / size
 * - 扩容条件: used/size > 1（没有BGSAVE时）或 > 5（有BGSAVE时）
 * - 缩容条件: used/size < 0.1
 *
 * 时间复杂度：
 * - get/put/delete: 均摊O(1)，rehash期间可能O(N)但被分摊到多次操作
 * - 渐进式rehash期间，查找/插入会同时查两个表
 *
 * 本实现使用Java简化，但保留了渐进式rehash的核心思想。
 */
public class RedisHash {

    /** 主表 */
    private Map<String, String> ht0;

    /** rehash时使用的第二张表 */
    private Map<String, String> ht1;

    /** 是否正在rehash */
    private boolean rehashing;

    /** rehash进度（对应bucket索引） */
    private int rehashIdx;

    /** 总元素数 */
    private int used;

    /** 初始容量 */
    private static final int INITIAL_CAPACITY = 4;

    /** 扩容阈值 */
    private static final int EXPAND_THRESHOLD = 1;

    public RedisHash() {
        this.ht0 = new LinkedHashMap<>(INITIAL_CAPACITY);
        this.ht1 = null;
        this.rehashing = false;
        this.rehashIdx = 0;
        this.used = 0;
    }

    /**
     * 设置字段值 - O(1)均摊
     */
    public void put(String field, String value) {
        // rehash期间，先执行一步rehash
        if (rehashing) {
            stepRehash();
        }

        boolean isNew;
        if (rehashing) {
            // rehash期间：先查ht1，再查ht0
            isNew = !ht1.containsKey(field) && !ht0.containsKey(field);
            ht1.put(field, value);
        } else {
            isNew = !ht0.containsKey(field);
            ht0.put(field, value);
        }

        if (isNew) {
            used++;
            // 检查是否需要开始rehash
            if (!rehashing && ht0.size() > INITIAL_CAPACITY * EXPAND_THRESHOLD) {
                startRehash();
            }
        }
    }

    /**
     * 获取字段值 - O(1)
     */
    public String get(String field) {
        if (rehashing) {
            stepRehash();
            String val = ht1.get(field);
            return val != null ? val : ht0.get(field);
        }
        return ht0.get(field);
    }

    /**
     * 删除字段 - O(1)
     */
    public boolean remove(String field) {
        if (rehashing) {
            stepRehash();
        }

        boolean removed;
        if (rehashing) {
            removed = ht1.remove(field) != null || ht0.remove(field) != null;
        } else {
            removed = ht0.remove(field) != null;
        }

        if (removed) {
            used--;
        }
        return removed;
    }

    /**
     * 判断字段是否存在 - O(1)
     */
    public boolean containsField(String field) {
        if (rehashing) {
            stepRehash();
            return ht1.containsKey(field) || ht0.containsKey(field);
        }
        return ht0.containsKey(field);
    }

    /**
     * 获取所有字段
     */
    public Set<String> fields() {
        if (rehashing) {
            finishRehash();
        }
        return Collections.unmodifiableSet(ht0.keySet());
    }

    /**
     * 获取所有值
     */
    public Collection<String> values() {
        if (rehashing) {
            finishRehash();
        }
        return Collections.unmodifiableCollection(ht0.values());
    }

    /**
     * 获取所有键值对
     */
    public Set<Map.Entry<String, String>> entries() {
        if (rehashing) {
            finishRehash();
        }
        return Collections.unmodifiableSet(ht0.entrySet());
    }

    /**
     * 获取所有字段和值的交错列表 [field1, value1, field2, value2, ...]
     */
    public List<String> fieldValues() {
        if (rehashing) {
            finishRehash();
        }
        List<String> result = new ArrayList<>(used * 2);
        for (Map.Entry<String, String> entry : ht0.entrySet()) {
            result.add(entry.getKey());
            result.add(entry.getValue());
        }
        return result;
    }

    public int size() {
        return used;
    }

    public boolean isEmpty() {
        return used == 0;
    }

    /**
     * 开始渐进式rehash
     */
    private void startRehash() {
        ht1 = new LinkedHashMap<>(ht0.size() * 2);
        rehashing = true;
        rehashIdx = 0;
    }

    /**
     * 执行一步rehash：迁移一些bucket
     * 每次迁移的bucket数量与当前操作的复杂度成正比
     */
    private void stepRehash() {
        if (!rehashing) return;

        // 每次迁移最多4个entry
        List<Map.Entry<String, String>> entries = new ArrayList<>(ht0.entrySet());
        int migrated = 0;
        Iterator<Map.Entry<String, String>> it = entries.iterator();

        // 简化实现：每次从ht0移出一个元素到ht1
        while (it.hasNext() && migrated < 1) {
            Map.Entry<String, String> entry = it.next();
            ht1.put(entry.getKey(), entry.getValue());
            ht0.remove(entry.getKey());
            migrated++;
        }

        if (ht0.isEmpty()) {
            finishRehash();
        }
    }

    /**
     * 完成rehash：交换ht0和ht1
     */
    private void finishRehash() {
        if (!rehashing) return;
        ht0 = ht1;
        ht1 = null;
        rehashing = false;
        rehashIdx = 0;
    }
}
