package com.miniredis.protocol.encoder;

import com.miniredis.protocol.model.*;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.nio.charset.StandardCharsets;

/**
 * RESP协议编码器。
 *
 * 将RespMessage对象编码为RESP协议字节序列，用于发送给redis-cli客户端。
 *
 * 编码格式：
 * - Simple String: +<content>\r\n
 * - Error:         -<content>\r\n
 * - Integer:       :<number>\r\n
 * - Bulk String:   $<length>\r\n<data>\r\n  或 $-1\r\n(null)
 * - Array:         *<count>\r\n<element1><element2>... 或 *-1\r\n(null)
 */
public class RespEncoder {

    /**
     * 将RespMessage编码为字节数组
     */
    public static byte[] encode(RespMessage message) {
        return message.encode();
    }

    /**
     * 将RespMessage编码为Netty ByteBuf
     */
    public static ByteBuf encodeToByteBuf(RespMessage message) {
        return Unpooled.wrappedBuffer(encode(message));
    }

    /**
     * 编码Simple String
     */
    public static byte[] encodeSimpleString(String content) {
        return new RespSimpleString(content).encode();
    }

    /**
     * 编码Error
     */
    public static byte[] encodeError(String content) {
        return new RespError(content).encode();
    }

    /**
     * 编码Integer
     */
    public static byte[] encodeInteger(long value) {
        return new RespInteger(value).encode();
    }

    /**
     * 编码Bulk String
     */
    public static byte[] encodeBulkString(String content) {
        if (content == null) {
            return RespBulkString.nullInstance().encode();
        }
        return new RespBulkString(content).encode();
    }

    /**
     * 编码null Bulk String ($-1)
     */
    public static byte[] encodeNullBulkString() {
        return RespBulkString.nullInstance().encode();
    }

    /**
     * 编码Array
     */
    public static byte[] encodeArray(RespMessage... elements) {
        return new RespArray(elements).encode();
    }
}
