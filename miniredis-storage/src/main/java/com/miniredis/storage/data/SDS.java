package com.miniredis.storage.data;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * SDS (Simple Dynamic String) - Redis动态字符串实现。
 *
 * 设计思想：
 * Redis不直接使用C字符串，而是自己实现了SDS。原因：
 * 1. O(1)获取长度：C字符串需要遍历到\0，SDS直接记录len字段
 * 2. 二进制安全：可以存储任意字节，包括\0
 * 3. 减少内存重分配：预分配空间策略（<1MB翻倍，>=1MB每次+1MB）
 * 4. 兼容部分C字符串函数：末尾自动加\0
 *
 * 本实现简化为Java版本：
 * - 使用byte[]存储（二进制安全）
 * - 记录length（O(1)长度获取）
 * - 空闲空间概念（free字段）
 *
 * 时间复杂度：
 * - length(): O(1)
 * - 获取字节: O(1)
 * - append(): 均摊O(1)，有预分配
 */
public class SDS {

    private byte[] bytes;
    private int length;
    private int free;

    public SDS(byte[] bytes) {
        this.bytes = bytes;
        this.length = bytes.length;
        this.free = 0;
    }

    public SDS(String str) {
        this(str.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 从字节数组创建SDS
     */
    public static SDS from(byte[] bytes) {
        return new SDS(bytes);
    }

    /**
     * 从字符串创建SDS
     */
    public static SDS from(String str) {
        return new SDS(str);
    }

    /**
     * 获取字符串长度 - O(1)
     * 这是SDS相对于C字符串的核心优势之一
     */
    public int length() {
        return length;
    }

    /**
     * 获取空闲空间大小
     */
    public int free() {
        return free;
    }

    /**
     * 获取字节数组（仅包含有效数据）
     */
    public byte[] bytes() {
        return Arrays.copyOf(bytes, length);
    }

    /**
     * 直接获取内部字节数组引用（不复制，高性能场景使用）
     */
    public byte[] rawBytes() {
        return bytes;
    }

    /**
     * 获取指定位置的字节 - O(1)
     */
    public byte byteAt(int index) {
        if (index < 0 || index >= length) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Length: " + length);
        }
        return bytes[index];
    }

    /**
     * 追加内容 - 均摊O(n)，n为追加内容长度
     *
     * 预分配策略（模拟Redis）：
     * - 如果追加后总长度 < 1MB，空间翻倍
     * - 如果追加后总长度 >= 1MB，每次多分配1MB
     */
    public SDS append(byte[] data) {
        int newLen = length + data.length;
        if (newLen > length + free) {
            // 需要扩容
            int allocLen = calcAllocLen(newLen);
            bytes = Arrays.copyOf(bytes, allocLen);
            free = allocLen - length;
        }
        System.arraycopy(data, 0, bytes, length, data.length);
        length = newLen;
        free = bytes.length - length;
        return this;
    }

    public SDS append(String str) {
        return append(str.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 转换为String
     */
    public String toString() {
        return new String(bytes, 0, length, StandardCharsets.UTF_8);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null) return false;
        if (o instanceof SDS other) {
            return length == other.length && Arrays.equals(bytes, 0, length, other.bytes, 0, length);
        }
        if (o instanceof String s) {
            return toString().equals(s);
        }
        return false;
    }

    @Override
    public int hashCode() {
        // 与String相同的hashCode，保证SDS和String互换时HashMap行为一致
        int h = 0;
        for (int i = 0; i < length; i++) {
            h = 31 * h + (bytes[i] & 0xFF);
        }
        return h;
    }

    /**
     * 计算分配长度（模拟Redis预分配策略）
     */
    private int calcAllocLen(int needed) {
        if (needed < 1024 * 1024) { // < 1MB: 翻倍
            return needed * 2;
        } else { // >= 1MB: 每次多1MB
            return needed + 1024 * 1024;
        }
    }
}
