package com.miniredis.protocol.model;

import java.nio.charset.StandardCharsets;

/**
 * RESP Simple String: +OK\r\n
 * 用于简单的状态回复，不能包含\r\n
 */
public class RespSimpleString extends RespMessage {

    private final String content;

    public RespSimpleString(String content) {
        super(RespType.SIMPLE_STRING);
        this.content = content;
    }

    public String getContent() {
        return content;
    }

    @Override
    public byte[] encode() {
        return ("+" + content + "\r\n").getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public String toString() {
        return content;
    }

    public static final RespSimpleString OK = new RespSimpleString("OK");
    public static final RespSimpleString PONG = new RespSimpleString("PONG");
}
