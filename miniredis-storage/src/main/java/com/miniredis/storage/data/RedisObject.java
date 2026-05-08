package com.miniredis.storage.data;

/**
 * Redis对象封装。
 *
 * Redis中每个value都是一个RedisObject，包含：
 * - type: 数据类型(STRING, LIST, HASH, SET, ZSET)
 * - encoding: 底层编码方式(raw, int, hashtable, ziplist, skiplist等)
 * - ptr: 实际数据引用
 *
 * 这种设计允许Redis根据数据大小自动选择最高效的编码方式。
 * 例如：小整数直接用int编码，省去字符串分配；小hash用ziplist而非hashtable。
 *
 * 本实现简化了编码切换，但保留了type+data的结构。
 */
public class RedisObject {

    /** 数据类型枚举 */
    public enum ObjectType {
        STRING, LIST, HASH, SET, ZSET
    }

    private final ObjectType type;
    private volatile Object data;

    public RedisObject(ObjectType type, Object data) {
        this.type = type;
        this.data = data;
    }

    public ObjectType getType() {
        return type;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    @Override
    public String toString() {
        return "RedisObject{type=" + type + ", data=" + data + "}";
    }
}
