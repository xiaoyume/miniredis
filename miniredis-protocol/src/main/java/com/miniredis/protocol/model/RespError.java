package com.miniredis.protocol.model;

import java.nio.charset.StandardCharsets;

/**
 * RESP Error: -ERR message\r\n
 * 用于错误回复，格式为 -ERR_TYPE message
 */
public class RespError extends RespMessage {

    private final String content;

    public RespError(String content) {
        super(RespType.ERROR);
        this.content = content;
    }

    public String getContent() {
        return content;
    }

    @Override
    public byte[] encode() {
        return ("-" + content + "\r\n").getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public String toString() {
        return "(error) " + content;
    }
}
