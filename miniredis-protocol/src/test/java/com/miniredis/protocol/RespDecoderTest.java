package com.miniredis.protocol;

import com.miniredis.protocol.decoder.RespDecoder;
import com.miniredis.protocol.model.*;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RespDecoderTest {

    @Test
    void testDecodeSimpleString() {
        RespDecoder decoder = new RespDecoder();
        ByteBuf buf = Unpooled.wrappedBuffer("+OK\r\n".getBytes(StandardCharsets.UTF_8));
        decoder.feed(buf);
        RespMessage msg = decoder.decode();
        assertNotNull(msg);
        assertInstanceOf(RespSimpleString.class, msg);
        assertEquals("OK", ((RespSimpleString) msg).getContent());
    }

    @Test
    void testDecodeError() {
        RespDecoder decoder = new RespDecoder();
        ByteBuf buf = Unpooled.wrappedBuffer("-ERR unknown command\r\n".getBytes(StandardCharsets.UTF_8));
        decoder.feed(buf);
        RespMessage msg = decoder.decode();
        assertNotNull(msg);
        assertInstanceOf(RespError.class, msg);
        assertEquals("ERR unknown command", ((RespError) msg).getContent());
    }

    @Test
    void testDecodeInteger() {
        RespDecoder decoder = new RespDecoder();
        ByteBuf buf = Unpooled.wrappedBuffer(":1000\r\n".getBytes(StandardCharsets.UTF_8));
        decoder.feed(buf);
        RespMessage msg = decoder.decode();
        assertNotNull(msg);
        assertInstanceOf(RespInteger.class, msg);
        assertEquals(1000, ((RespInteger) msg).getValue());
    }

    @Test
    void testDecodeBulkString() {
        RespDecoder decoder = new RespDecoder();
        ByteBuf buf = Unpooled.wrappedBuffer("$5\r\nhello\r\n".getBytes(StandardCharsets.UTF_8));
        decoder.feed(buf);
        RespMessage msg = decoder.decode();
        assertNotNull(msg);
        assertInstanceOf(RespBulkString.class, msg);
        assertEquals("hello", ((RespBulkString) msg).getContentAsString());
    }

    @Test
    void testDecodeNullBulkString() {
        RespDecoder decoder = new RespDecoder();
        ByteBuf buf = Unpooled.wrappedBuffer("$-1\r\n".getBytes(StandardCharsets.UTF_8));
        decoder.feed(buf);
        RespMessage msg = decoder.decode();
        assertNotNull(msg);
        assertInstanceOf(RespBulkString.class, msg);
        assertTrue(msg.isNull());
    }

    @Test
    void testDecodeArray() {
        RespDecoder decoder = new RespDecoder();
        // *2\r\n$3\r\nGET\r\n$4\r\nname\r\n
        ByteBuf buf = Unpooled.wrappedBuffer("*2\r\n$3\r\nGET\r\n$4\r\nname\r\n".getBytes(StandardCharsets.UTF_8));
        decoder.feed(buf);
        RespMessage msg = decoder.decode();
        assertNotNull(msg);
        assertInstanceOf(RespArray.class, msg);
        RespArray array = (RespArray) msg;
        assertEquals(2, array.size());
        assertEquals("GET", ((RespBulkString) array.get(0)).getContentAsString());
        assertEquals("name", ((RespBulkString) array.get(1)).getContentAsString());
    }

    @Test
    void testDecodePartialData() {
        RespDecoder decoder = new RespDecoder();
        // 分两次喂入数据
        decoder.feed(Unpooled.wrappedBuffer("+OK".getBytes(StandardCharsets.UTF_8)));
        assertNull(decoder.decode()); // 数据不完整
        decoder.feed(Unpooled.wrappedBuffer("\r\n".getBytes(StandardCharsets.UTF_8)));
        RespMessage msg = decoder.decode();
        assertNotNull(msg);
        assertEquals("OK", ((RespSimpleString) msg).getContent());
    }

    @Test
    void testDecodeMultipleMessages() {
        RespDecoder decoder = new RespDecoder();
        decoder.feed(Unpooled.wrappedBuffer("+OK\r\n:42\r\n".getBytes(StandardCharsets.UTF_8)));
        List<RespMessage> messages = decoder.decodeAll();
        assertEquals(2, messages.size());
        assertInstanceOf(RespSimpleString.class, messages.get(0));
        assertInstanceOf(RespInteger.class, messages.get(1));
    }

    @Test
    void testEncodeAndDecode() {
        // 编码
        RespArray original = new RespArray(
                new RespBulkString("SET"),
                new RespBulkString("mykey"),
                new RespBulkString("myvalue")
        );
        byte[] encoded = original.encode();

        // 解码
        RespDecoder decoder = new RespDecoder();
        decoder.feed(Unpooled.wrappedBuffer(encoded));
        RespMessage decoded = decoder.decode();
        assertNotNull(decoded);
        assertInstanceOf(RespArray.class, decoded);
        RespArray array = (RespArray) decoded;
        assertEquals(3, array.size());
        assertEquals("SET", array.toArgs().get(0));
        assertEquals("mykey", array.toArgs().get(1));
        assertEquals("myvalue", array.toArgs().get(2));
    }
}
