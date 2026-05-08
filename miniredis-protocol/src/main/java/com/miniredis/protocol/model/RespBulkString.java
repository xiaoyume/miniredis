package com.miniredis.protocol.model;

import java.nio.charset.StandardCharsets;

/**
 * RESP Bulk String: $6\r\nhello\r\n
 * 二进制安全的字符串，可以包含任意字节，包括\r\n。
 * $-1\r\n 表示null bulk string。
 */
public class RespBulkString extends RespMessage {

    private final byte[] content;
    private final boolean isNull;

    public RespBulkString(byte[] content) {
        super(RespType.BULK_STRING);
        this.content = content;
        this.isNull = (content == null);
    }

    public RespBulkString(String content) {
        super(RespType.BULK_STRING);
        this.content = content == null ? null : content.getBytes(StandardCharsets.UTF_8);
        this.isNull = (content == null);
    }

    /**
     * 创建null bulk string ($-1)
     */
    public static RespBulkString nullInstance() {
        return new RespBulkString((byte[]) null);
    }

    public byte[] getContent() {
        return content;
    }

    public String getContentAsString() {
        if (isNull) return null;
        return new String(content, StandardCharsets.UTF_8);
    }

    @Override
    public boolean isNull() {
        return isNull;
    }

    @Override
    public byte[] encode() {
        if (isNull) {
            return "$-1\r\n".getBytes(StandardCharsets.UTF_8);
        }
        // $<length>\r\n<data>\r\n
        byte[] lengthLine = ("$" + content.length + "\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[lengthLine.length + content.length + 2];
        System.arraycopy(lengthLine, 0, result, 0, lengthLine.length);
        System.arraycopy(content, 0, result, lengthLine.length, content.length);
        result[result.length - 2] = '\r';
        result[result.length - 1] = '\n';
        return result;
    }

    @Override
    public String toString() {
        if (isNull) return "(nil)";
        return "\"" + getContentAsString() + "\"";
    }
}
