package com.miniredis.protocol.model;

/**
 * RESP消息基类。
 * 所有RESP数据类型(SimpleString, Error, Integer, BulkString, Array)的抽象父类。
 */
public abstract class RespMessage {

    private final RespType type;

    protected RespMessage(RespType type) {
        this.type = type;
    }

    public RespType getType() {
        return type;
    }

    /**
     * 将消息编码为RESP字节序列
     */
    public abstract byte[] encode();

    /**
     * 判断是否为null(Bulk String的$-1和Array的*-1)
     */
    public boolean isNull() {
        return false;
    }
}
