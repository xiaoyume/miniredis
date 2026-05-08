package com.miniredis.storage.data;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Redis ZSet（有序集合）实现。
 *
 * 底层结构：跳表(SkipList) + 哈希表(HashMap)
 *
 * 为什么需要两个数据结构？
 * - 跳表：支持按score排序、范围查询O(logN)
 * - HashMap：支持按member查找score O(1)
 * - 两者配合：member->score映射用HashMap，排序用跳表
 *
 * 和Redis官方实现一致：
 * - dict: member -> score 的映射（快速判断member是否存在及获取score）
 * - zsl: 按score排序的跳表（快速范围查询、排名查询）
 *
 * 时间复杂度：
 * - ZADD: O(logN)
 * - ZSCORE: O(1)
 * - ZRANK: O(logN)
 * - ZRANGE: O(logN + M)
 * - ZREM: O(logN)
 */
public class RedisZSet {

    /** member -> score 映射 */
    private final Map<String, Double> dict;

    /** 跳表，按score排序 */
    private final SkipList zsl;

    public RedisZSet() {
        this.dict = new HashMap<>();
        this.zsl = new SkipList();
    }

    /**
     * 添加成员 - O(logN)
     *
     * @return 1=新成员, 0=更新分数
     */
    public int add(double score, String member) {
        Double oldScore = dict.get(member);
        if (oldScore != null) {
            // 分数相同，无需更新跳表
            if (oldScore == score) return 0;
            // 先从旧位置删除
            zsl.delete(oldScore, member);
        }
        dict.put(member, score);
        zsl.insert(score, member);
        return oldScore == null ? 1 : 0;
    }

    /**
     * 删除成员 - O(logN)
     *
     * @return 1=成功删除, 0=成员不存在
     */
    public int remove(String member) {
        Double score = dict.remove(member);
        if (score == null) return 0;
        zsl.delete(score, member);
        return 1;
    }

    /**
     * 获取成员分数 - O(1)
     */
    public Double getScore(String member) {
        return dict.get(member);
    }

    /**
     * 获取成员排名（从小到大，0开始）- O(logN)
     */
    public long getRank(String member) {
        Double score = dict.get(member);
        if (score == null) return -1;
        return zsl.getRank(score, member);
    }

    /**
     * 获取指定范围的成员（按排名，从小到大）- O(logN + M)
     */
    public List<String> range(int start, int stop) {
        if (start < 0) start = (int) zsl.getLength() + start;
        if (stop < 0) stop = (int) zsl.getLength() + stop;
        start = Math.max(0, start);
        stop = Math.min((int) zsl.getLength() - 1, stop);

        List<String> result = new ArrayList<>();
        if (start > stop || zsl.getLength() == 0) return result;

        SkipListNode node = zsl.getNodeByRank(start);
        for (int i = start; i <= stop && node != null; i++) {
            result.add(node.getMember());
            node = node.getLevels()[0].getForward();
        }
        return result;
    }

    /**
     * 获取成员数量 - O(1)
     */
    public int size() {
        return dict.size();
    }

    public boolean isEmpty() {
        return dict.isEmpty();
    }

    /**
     * 判断成员是否存在 - O(1)
     */
    public boolean contains(String member) {
        return dict.containsKey(member);
    }
}
