package com.miniredis.storage.data;

/**
 * 跳表节点。
 *
 * 跳表(Skip List)是Redis ZSet的核心数据结构之一。
 * 它通过多层链表实现O(logN)的查找，比平衡树实现更简单、范围查询更高效。
 *
 * 每个节点包含：
 * - member: 成员名（ZSET的value）
 * - score: 分数（用于排序）
 * - level[]: 各层的前进指针和跨度
 * - backward: 后退指针（用于逆序遍历）
 */
public class SkipListNode {

    /** 成员名 */
    private String member;

    /** 分数 */
    private double score;

    /** 后退指针，用于逆序遍历 */
    private SkipListNode backward;

    /** 层级数组 */
    private Level[] levels;

    public SkipListNode(String member, double score, int level) {
        this.member = member;
        this.score = score;
        this.levels = new Level[level];
        for (int i = 0; i < level; i++) {
            this.levels[i] = new Level();
        }
    }

    public String getMember() { return member; }
    public void setMember(String member) { this.member = member; }
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
    public SkipListNode getBackward() { return backward; }
    public void setBackward(SkipListNode backward) { this.backward = backward; }
    public Level[] getLevels() { return levels; }
    public int getLevel() { return levels.length; }

    /**
     * 跳表层级：前进指针 + 跨度
     * span用于计算排名：从头节点到目标节点的总跨度即为排名
     */
    public static class Level {
        /** 前进指针 */
        private SkipListNode forward;
        /** 跨度：从当前节点到forward节点之间跨越的节点数 */
        private long span;

        public SkipListNode getForward() { return forward; }
        public void setForward(SkipListNode forward) { this.forward = forward; }
        public long getSpan() { return span; }
        public void setSpan(long span) { this.span = span; }
    }
}
