package com.miniredis.storage.data;

import java.util.*;

/**
 * Redis List数据结构 - QuickList思想实现。
 *
 * 设计思想：
 * Redis 3.2+使用QuickList作为List的底层实现。
 * QuickList = 双向链表 + 压缩列表(ziplist)。
 *
 * 原理：
 * - 每个链表节点内部存储一个ziplist（本实现用ArrayList模拟）
 * - 这样既保留了链表的O(1)头尾插入，又通过ziplist减少了内存碎片
 * - 每个ziplist节点存储多个entry，减少了prev/next指针的内存开销
 *
 * 为什么不用纯LinkedList？
 * - LinkedList每个节点需要额外的prev/next指针（16字节对象头+2个引用）
 * - 当存储大量小元素时，指针开销远大于数据本身
 * - QuickList将多个元素打包到一个ziplist中，显著减少指针数量
 *
 * 为什么不用纯ArrayList？
 * - ArrayList头插需要O(N)移动所有元素
 * - QuickList只在链表头尾操作ziplist，头尾插入仍为O(1)
 *
 * 时间复杂度：
 * - 头/尾插入: O(1)
 * - 按索引访问: O(N)，N为总元素数
 * - 长度: O(1)
 */
public class QuickList {

    /** 链表节点，内部持有ArrayList模拟ziplist */
    private final LinkedList<List<String>> nodes;

    /** 总元素数 */
    private int size;

    /** 每个节点最大容量（模拟ziplist的字节限制） */
    private static final int NODE_MAX_SIZE = 256;

    public QuickList() {
        this.nodes = new LinkedList<>();
        this.size = 0;
    }

    /**
     * 从头部插入 - O(1)
     */
    public void lpush(String value) {
        if (nodes.isEmpty() || nodes.getFirst().size() >= NODE_MAX_SIZE) {
            nodes.addFirst(new ArrayList<>());
        }
        nodes.getFirst().add(0, value);
        size++;
    }

    /**
     * 从尾部插入 - O(1)
     */
    public void rpush(String value) {
        if (nodes.isEmpty() || nodes.getLast().size() >= NODE_MAX_SIZE) {
            nodes.addLast(new ArrayList<>());
        }
        nodes.getLast().add(value);
        size++;
    }

    /**
     * 从头部弹出 - O(1)
     */
    public String lpop() {
        if (nodes.isEmpty()) return null;
        List<String> first = nodes.getFirst();
        String value = first.remove(0);
        if (first.isEmpty()) {
            nodes.removeFirst();
        }
        size--;
        return value;
    }

    /**
     * 从尾部弹出 - O(1)
     */
    public String rpop() {
        if (nodes.isEmpty()) return null;
        List<String> last = nodes.getLast();
        String value = last.remove(last.size() - 1);
        if (last.isEmpty()) {
            nodes.removeLast();
        }
        size--;
        return value;
    }

    /**
     * 按索引获取元素 - O(N)
     */
    public String get(int index) {
        if (index < 0 || index >= size) return null;
        int offset = 0;
        for (List<String> node : nodes) {
            if (index < offset + node.size()) {
                return node.get(index - offset);
            }
            offset += node.size();
        }
        return null;
    }

    /**
     * 获取指定范围的元素 - O(N)
     * Redis LRANGE key start stop
     */
    public List<String> range(int start, int stop) {
        if (start < 0) start = size + start;
        if (stop < 0) stop = size + stop;
        start = Math.max(0, start);
        stop = Math.min(size - 1, stop);
        if (start > stop || size == 0) return Collections.emptyList();

        List<String> result = new ArrayList<>(stop - start + 1);
        int idx = 0;
        for (List<String> node : nodes) {
            for (String item : node) {
                if (idx >= start && idx <= stop) {
                    result.add(item);
                }
                if (idx > stop) return result;
                idx++;
            }
        }
        return result;
    }

    /**
     * 获取长度 - O(1)
     */
    public int size() {
        return size;
    }

    /**
     * 获取所有元素
     */
    public List<String> toList() {
        List<String> result = new ArrayList<>(size);
        for (List<String> node : nodes) {
            result.addAll(node);
        }
        return result;
    }
}
