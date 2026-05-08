package com.miniredis.storage.data;

import java.util.Random;

/**
 * 跳表(Skip List)实现 - Redis ZSet的核心数据结构。
 *
 * 为什么Redis选择跳表而非红黑树？
 * 1. 范围查询：跳表O(logN + M)，红黑树O(N)，跳表天然支持有序遍历
 * 2. 实现简单：跳表代码量远少于红黑树旋转操作
 * 3. 并发友好：跳表加锁粒度更细
 * 4. 内存局部性：跳表节点在内存中更连续
 *
 * 时间复杂度：
 * - 插入: O(logN)
 * - 删除: O(logN)
 * - 查找: O(logN)
 * - 范围查询: O(logN + M)，M为结果数
 * - 排名查询: O(logN)
 *
 * 空间复杂度: O(N)，每层指针的期望值为N/(1/p)
 * 当p=0.25时，额外指针数约为N/3
 */
public class SkipList {

    /** 最大层数 */
    private static final int MAX_LEVEL = 32;

    /** 层级晋升概率 */
    private static final double P = 0.25;

    private final SkipListNode header;
    private SkipListNode tail;
    private int level;   // 当前最大层数
    private long length; // 节点总数

    private final Random random = new Random();

    public SkipList() {
        this.header = new SkipListNode(null, 0, MAX_LEVEL);
        this.tail = null;
        this.level = 1;
        this.length = 0;
    }

    /**
     * 插入节点 - O(logN)
     *
     * 算法：
     * 1. 从最高层开始，沿forward指针查找插入位置
     * 2. 记录每层的前驱节点（update[]）和排名（rank[]）
     * 3. 随机生成新节点的层数
     * 4. 在每层插入新节点，调整forward和span
     */
    public SkipListNode insert(double score, String member) {
        // update[i]记录第i层中，新节点的前驱节点
        SkipListNode[] update = new SkipListNode[MAX_LEVEL];
        // rank[i]记录update[i]节点的排名
        long[] rank = new long[MAX_LEVEL];

        SkipListNode current = header;

        // 从最高层向下查找
        for (int i = level - 1; i >= 0; i--) {
            rank[i] = (i == level - 1) ? 0 : rank[i + 1];
            while (current.getLevels()[i].getForward() != null) {
                SkipListNode next = current.getLevels()[i].getForward();
                if (next.getScore() > score ||
                        (next.getScore() == score && next.getMember().compareTo(member) > 0)) {
                    break;
                }
                rank[i] += current.getLevels()[i].getSpan();
                current = next;
            }
            update[i] = current;
        }

        // 随机生成层数
        int newLevel = randomLevel();
        if (newLevel > level) {
            for (int i = level; i < newLevel; i++) {
                rank[i] = 0;
                update[i] = header;
                update[i].getLevels()[i].setSpan(length);
            }
            level = newLevel;
        }

        // 创建新节点
        SkipListNode newNode = new SkipListNode(member, score, newLevel);

        // 在每层插入新节点
        for (int i = 0; i < newLevel; i++) {
            newNode.getLevels()[i].setForward(update[i].getLevels()[i].getForward());
            update[i].getLevels()[i].setForward(newNode);

            // 更新span
            newNode.getLevels()[i].setSpan(
                    update[i].getLevels()[i].getSpan() - (rank[0] - rank[i]));
            update[i].getLevels()[i].setSpan(rank[0] - rank[i] + 1);
        }

        // 未涉及的更高层，span+1（因为多了一个节点）
        for (int i = newLevel; i < level; i++) {
            update[i].getLevels()[i].setSpan(update[i].getLevels()[i].getSpan() + 1);
        }

        // 设置后退指针
        newNode.setBackward((update[0] == header) ? null : update[0]);
        if (newNode.getLevels()[0].getForward() != null) {
            newNode.getLevels()[0].getForward().setBackward(newNode);
        } else {
            tail = newNode;
        }

        length++;
        return newNode;
    }

    /**
     * 删除节点 - O(logN)
     */
    public void delete(double score, String member) {
        SkipListNode[] update = new SkipListNode[MAX_LEVEL];
        SkipListNode current = header;

        for (int i = level - 1; i >= 0; i--) {
            while (current.getLevels()[i].getForward() != null) {
                SkipListNode next = current.getLevels()[i].getForward();
                if (next.getScore() > score ||
                        (next.getScore() == score && next.getMember().compareTo(member) >= 0)) {
                    break;
                }
                current = next;
            }
            update[i] = current;
        }

        current = current.getLevels()[0].getForward();
        if (current != null && current.getScore() == score && current.getMember().equals(member)) {
            deleteNode(current, update);
        }
    }

    /**
     * 查找节点 - O(logN)
     */
    public SkipListNode find(double score, String member) {
        SkipListNode current = header;
        for (int i = level - 1; i >= 0; i--) {
            while (current.getLevels()[i].getForward() != null) {
                SkipListNode next = current.getLevels()[i].getForward();
                if (next.getScore() > score ||
                        (next.getScore() == score && next.getMember().compareTo(member) >= 0)) {
                    break;
                }
                current = next;
            }
        }
        current = current.getLevels()[0].getForward();
        if (current != null && current.getScore() == score && current.getMember().equals(member)) {
            return current;
        }
        return null;
    }

    /**
     * 获取排名（从0开始）- O(logN)
     */
    public long getRank(double score, String member) {
        long rank = 0;
        SkipListNode current = header;

        for (int i = level - 1; i >= 0; i--) {
            while (current.getLevels()[i].getForward() != null) {
                SkipListNode next = current.getLevels()[i].getForward();
                if (next.getScore() > score ||
                        (next.getScore() == score && next.getMember().compareTo(member) > 0)) {
                    break;
                }
                rank += current.getLevels()[i].getSpan();
                current = next;
            }
        }

        if (current.getMember() != null && current.getMember().equals(member)) {
            return rank - 1;
        }
        return -1; // not found
    }

    /**
     * 获取指定排名的节点（从0开始）- O(logN)
     */
    public SkipListNode getNodeByRank(long rank) {
        if (rank < 0 || rank >= length) return null;

        long traversed = 0;
        SkipListNode current = header;

        for (int i = level - 1; i >= 0; i--) {
            while (current.getLevels()[i].getForward() != null) {
                if (traversed + current.getLevels()[i].getSpan() > rank + 1) {
                    break;
                }
                traversed += current.getLevels()[i].getSpan();
                current = current.getLevels()[i].getForward();
            }
        }

        return current;
    }

    /**
     * 获取第一个节点（最小score）
     */
    public SkipListNode first() {
        return header.getLevels()[0].getForward();
    }

    /**
     * 获取最后一个节点（最大score）
     */
    public SkipListNode last() {
        return tail;
    }

    public long getLength() {
        return length;
    }

    public int getLevel() {
        return level;
    }

    /**
     * 删除节点的内部实现
     */
    private void deleteNode(SkipListNode node, SkipListNode[] update) {
        for (int i = 0; i < level; i++) {
            if (update[i].getLevels()[i].getForward() == node) {
                update[i].getLevels()[i].setSpan(
                        update[i].getLevels()[i].getSpan() + node.getLevels()[i].getSpan() - 1);
                update[i].getLevels()[i].setForward(node.getLevels()[i].getForward());
            } else {
                update[i].getLevels()[i].setSpan(
                        update[i].getLevels()[i].getSpan() - 1);
            }
        }

        if (node.getLevels()[0].getForward() != null) {
            node.getLevels()[0].getForward().setBackward(node.getBackward());
        } else {
            tail = node.getBackward();
        }

        // 缩减层级
        while (level > 1 && header.getLevels()[level - 1].getForward() == null) {
            level--;
        }

        length--;
    }

    /**
     * 随机生成层数
     * 概率p=0.25，期望层数约为1/(1-p) = 1.33
     */
    private int randomLevel() {
        int lvl = 1;
        while (random.nextDouble() < P && lvl < MAX_LEVEL) {
            lvl++;
        }
        return lvl;
    }
}
