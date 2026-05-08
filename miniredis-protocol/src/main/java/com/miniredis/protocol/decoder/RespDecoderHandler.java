package com.miniredis.protocol.decoder;

import com.miniredis.protocol.model.RespMessage;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Netty入站解码Handler。
 *
 * 将TCP字节流解码为RespMessage对象。
 * 继承ByteToMessageDecoder，Netty会自动处理字节累积。
 *
 * Pipeline位置: TCP ByteBuf -> [RespDecoderHandler] -> RespMessage -> CommandHandler
 */
public class RespDecoderHandler extends ByteToMessageDecoder {

    private static final Logger log = LoggerFactory.getLogger(RespDecoderHandler.class);

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        while (in.isReadable()) {
            in.markReaderIndex();
            RespMessage message = decodeOne(in);
            if (message == null) {
                in.resetReaderIndex();
                break;
            }
            out.add(message);
        }
    }

    private RespMessage decodeOne(ByteBuf in) {
        if (!in.isReadable()) return null;

        byte typeByte = in.readByte();
        return switch (typeByte) {
            case '+' -> decodeSimpleString(in);
            case '-' -> decodeError(in);
            case ':' -> decodeInteger(in);
            case '$' -> decodeBulkString(in);
            case '*' -> decodeArray(in);
            default -> {
                log.warn("Unknown RESP type prefix: 0x{}", Integer.toHexString(typeByte & 0xFF));
                yield null;
            }
        };
    }

    private RespMessage decodeSimpleString(ByteBuf in) {
        String line = readLine(in);
        return line == null ? null : new com.miniredis.protocol.model.RespSimpleString(line);
    }

    private RespMessage decodeError(ByteBuf in) {
        String line = readLine(in);
        return line == null ? null : new com.miniredis.protocol.model.RespError(line);
    }

    private RespMessage decodeInteger(ByteBuf in) {
        String line = readLine(in);
        if (line == null) return null;
        try {
            return new com.miniredis.protocol.model.RespInteger(Long.parseLong(line));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private RespMessage decodeBulkString(ByteBuf in) {
        String lengthLine = readLine(in);
        if (lengthLine == null) return null;
        int length;
        try {
            length = Integer.parseInt(lengthLine);
        } catch (NumberFormatException e) {
            return null;
        }
        if (length == -1) return com.miniredis.protocol.model.RespBulkString.nullInstance();
        if (length < 0 || in.readableBytes() < length + 2) return null;
        byte[] content = new byte[length];
        in.readBytes(content);
        byte cr = in.readByte();
        byte lf = in.readByte();
        if (cr != '\r' || lf != '\n') return null;
        return new com.miniredis.protocol.model.RespBulkString(content);
    }

    private RespMessage decodeArray(ByteBuf in) {
        String countLine = readLine(in);
        if (countLine == null) return null;
        int count;
        try {
            count = Integer.parseInt(countLine);
        } catch (NumberFormatException e) {
            return null;
        }
        if (count == -1) return com.miniredis.protocol.model.RespArray.nullInstance();
        if (count < 0) return null;

        var elements = new java.util.ArrayList<RespMessage>(count);
        for (int i = 0; i < count; i++) {
            in.markReaderIndex();
            RespMessage element = decodeOne(in);
            if (element == null) {
                in.resetReaderIndex();
                return null;
            }
            elements.add(element);
        }
        return new com.miniredis.protocol.model.RespArray(elements);
    }

    private String readLine(ByteBuf in) {
        int readable = in.readableBytes();
        for (int i = 0; i < readable - 1; i++) {
            if (in.getByte(in.readerIndex() + i) == '\r'
                    && in.getByte(in.readerIndex() + i + 1) == '\n') {
                byte[] lineBytes = new byte[i];
                in.readBytes(lineBytes);
                in.skipBytes(2);
                return new String(lineBytes, java.nio.charset.StandardCharsets.UTF_8);
            }
        }
        return null;
    }
}
