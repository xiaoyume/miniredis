package com.miniredis.protocol.model;

import java.nio.charset.StandardCharsets;

/**
 * RESP Integer: :1000\r\n
 * 用于整数回复
 */
public class RespInteger extends RespMessage {

    private final long value;

    public RespInteger(long value) {
        super(RespType.INTEGER);
        this.value = value;
    }

    public long getValue() {
        return value;
    }

    @Override
    public byte[] encode() {
        return (":" + value + "\r\n").getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public String toString() {
        return "(integer) " + value;
    }
}
