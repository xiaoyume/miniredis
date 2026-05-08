package com.miniredis.storage.data;

import java.util.*;

/**
 * Redis Set（集合）实现。
 *
 * 底层结构：基于HashMap实现（类似Redis dict）
 *
 * Redis中Set的底层编码：
 * - intset: 全是整数且元素数量少时使用（本实现简化跳过）
 * - hashtable: 其他情况使用
 *
 * Set本质就是一个value为null的HashMap（Redis实现中value为NULL的dictEntry）。
 *
 * 时间复杂度：
 * - SADD: O(1)
 * - SREM: O(1)
 * - SISMEMBER: O(1)
 * - SMEMBERS: O(N)
 * - SINTER: O(N*M)（N为最小集合大小）
 */
public class RedisSet {

    private final Set<String> members;

    public RedisSet() {
        this.members = new LinkedHashSet<>();
    }

    /**
     * 添加成员 - O(1)
     *
     * @return 1=新成员, 0=已存在
     */
    public int add(String member) {
        return members.add(member) ? 1 : 0;
    }

    /**
     * 批量添加 - O(N)
     */
    public int addAll(Collection<String> newMembers) {
        int count = 0;
        for (String m : newMembers) {
            if (members.add(m)) count++;
        }
        return count;
    }

    /**
     * 删除成员 - O(1)
     *
     * @return 1=成功, 0=不存在
     */
    public int remove(String member) {
        return members.remove(member) ? 1 : 0;
    }

    /**
     * 判断是否是成员 - O(1)
     */
    public boolean isMember(String member) {
        return members.contains(member);
    }

    /**
     * 获取所有成员 - O(N)
     */
    public Set<String> members() {
        return Collections.unmodifiableSet(members);
    }

    /**
     * 随机获取count个成员 - O(N)
     */
    public List<String> randomMembers(int count) {
        if (members.isEmpty()) return Collections.emptyList();
        List<String> list = new ArrayList<>(members);
        Collections.shuffle(list);
        if (count > list.size()) count = list.size();
        return list.subList(0, count);
    }

    /**
     * 随机弹出成员 - O(N)
     */
    public String pop() {
        if (members.isEmpty()) return null;
        Iterator<String> it = members.iterator();
        String val = it.next();
        it.remove();
        return val;
    }

    /**
     * 获取成员数 - O(1)
     */
    public int size() {
        return members.size();
    }

    public boolean isEmpty() {
        return members.isEmpty();
    }
}
