package com.miniredis.protocol.decoder;

import com.miniredis.protocol.model.*;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * RESP协议解码器。
 *
 * 负责将TCP字节流解析为RespMessage对象。
 * 采用状态机方式逐字节解析，支持部分读取（处理TCP粘包/拆包）。
 *
 * 解析流程：
 * 1. 读取第一个字节确定类型前缀 (+, -, :, $, *)
 * 2. 根据类型执行不同的解析逻辑
 * 3. SimpleString/Error/Integer: 读到\r\n为止
 * 4. BulkString: 先读长度，再读对应长度的数据
 * 5. Array: 先读元素个数，再递归解析每个元素
 *
 * 时间复杂度: O(n)，n为输入字节数，每个字节最多被读取一次。
 */
public class RespDecoder {

    private static final Logger log = LoggerFactory.getLogger(RespDecoder.class);

    private static final byte CR = '\r';
    private static final byte LF = '\n';

    private final ByteBuf buffer = Unpooled.buffer();

    /**
     * 向解码器喂入新到达的字节数据
     */
    public void feed(ByteBuf data) {
        buffer.writeBytes(data);
    }

    /**
     * 尝试从缓冲区中解码一个完整的RESP消息。
     *
     * @return 解码成功返回RespMessage，数据不足返回null
     */
    public RespMessage decode() {
        if (buffer.readableBytes() == 0) {
            return null;
        }

        // 标记当前读位置，解析失败时可以回退
        buffer.markReaderIndex();

        byte typeByte = buffer.readByte();
        return switch (typeByte) {
            case '+' -> decodeSimpleString();
            case '-' -> decodeError();
            case ':' -> decodeInteger();
            case '$' -> decodeBulkString();
            case '*' -> decodeArray();
            default -> {
                // 未知类型，回退并丢弃该字节
                buffer.resetReaderIndex();
                log.warn("Unknown RESP type prefix: 0x{}", Integer.toHexString(typeByte & 0xFF));
                yield null;
            }
        };
    }

    /**
     * 批量解码：尽可能多地解码消息
     */
    public List<RespMessage> decodeAll() {
        List<RespMessage> messages = new ArrayList<>();
        RespMessage msg;
        while ((msg = decode()) != null) {
            messages.add(msg);
        }
        return messages;
    }

    /**
     * 解码Simple String: +<content>\r\n
     */
    private RespSimpleString decodeSimpleString() {
        String line = readLine();
        if (line == null) {
            buffer.resetReaderIndex();
            return null;
        }
        return new RespSimpleString(line);
    }

    /**
     * 解码Error: -<content>\r\n
     */
    private RespError decodeError() {
        String line = readLine();
        if (line == null) {
            buffer.resetReaderIndex();
            return null;
        }
        return new RespError(line);
    }

    /**
     * 解码Integer: :<number>\r\n
     */
    private RespInteger decodeInteger() {
        String line = readLine();
        if (line == null) {
            buffer.resetReaderIndex();
            return null;
        }
        try {
            long value = Long.parseLong(line);
            return new RespInteger(value);
        } catch (NumberFormatException e) {
            log.warn("Invalid RESP integer: {}", line);
            return null;
        }
    }

    /**
     * 解码Bulk String: $<length>\r\n<data>\r\n
     * $-1\r\n 表示null
     */
    private RespBulkString decodeBulkString() {
        String lengthLine = readLine();
        if (lengthLine == null) {
            buffer.resetReaderIndex();
            return null;
        }

        int length;
        try {
            length = Integer.parseInt(lengthLine);
        } catch (NumberFormatException e) {
            log.warn("Invalid bulk string length: {}", lengthLine);
            return null;
        }

        // null bulk string
        if (length == -1) {
            return RespBulkString.nullInstance();
        }

        if (length < 0) {
            log.warn("Invalid bulk string length: {}", length);
            return null;
        }

        // 需要 length + 2 (\r\n) 字节
        if (buffer.readableBytes() < length + 2) {
            buffer.resetReaderIndex();
            return null;
        }

        byte[] content = new byte[length];
        buffer.readBytes(content);

        // 读取并验证 \r\n 结尾
        byte cr = buffer.readByte();
        byte lf = buffer.readByte();
        if (cr != CR || lf != LF) {
            log.warn("Expected \\r\\n after bulk string data, got: 0x{} 0x{}",
                    Integer.toHexString(cr & 0xFF), Integer.toHexString(lf & 0xFF));
            return null;
        }

        return new RespBulkString(content);
    }

    /**
     * 解码Array: *<count>\r\n<element1><element2>...
     * *-1\r\n 表示null
     */
    private RespArray decodeArray() {
        String countLine = readLine();
        if (countLine == null) {
            buffer.resetReaderIndex();
            return null;
        }

        int count;
        try {
            count = Integer.parseInt(countLine);
        } catch (NumberFormatException e) {
            log.warn("Invalid array count: {}", countLine);
            return null;
        }

        // null array
        if (count == -1) {
            return RespArray.nullInstance();
        }

        if (count < 0) {
            log.warn("Invalid array count: {}", count);
            return null;
        }

        List<RespMessage> elements = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            RespMessage element = decode();
            if (element == null) {
                // 数据不足，回退整个array的解析
                buffer.resetReaderIndex();
                return null;
            }
            elements.add(element);
        }

        return new RespArray(elements);
    }

    /**
     * 从缓冲区读取一行（到\r\n为止），不包含\r\n。
     * 如果没有找到\r\n，返回null。
     */
    private String readLine() {
        int readable = buffer.readableBytes();
        for (int i = 0; i < readable - 1; i++) {
            if (buffer.getByte(buffer.readerIndex() + i) == CR
                    && buffer.getByte(buffer.readerIndex() + i + 1) == LF) {
                byte[] lineBytes = new byte[i];
                buffer.readBytes(lineBytes);
                buffer.skipBytes(2); // skip \r\n
                return new String(lineBytes, StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    /**
     * 重置解码器状态（用于连接断开时清理）
     */
    public void reset() {
        buffer.clear();
    }
}
