package com.miniredis.protocol.model;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * RESP Array: *2\r\n$3\r\nGET\r\n$4\r\nname\r\n
 * 用于命令请求和批量回复。
 * *-1\r\n 表示null array。
 *
 * 客户端发送的命令就是以Array形式编码的，例如：
 * *3\r\n$3\r\nSET\r\n$5\r\nmykey\r\n$7\r\nmyvalue\r\n
 * 表示 SET mykey myvalue
 */
public class RespArray extends RespMessage {

    private final List<RespMessage> elements;
    private final boolean isNull;

    public RespArray(List<RespMessage> elements) {
        super(RespType.ARRAY);
        this.elements = elements == null ? null : Collections.unmodifiableList(elements);
        this.isNull = (elements == null);
    }

    public RespArray(RespMessage... elements) {
        super(RespType.ARRAY);
        this.elements = elements == null ? null : List.of(elements);
        this.isNull = (elements == null);
    }

    /**
     * 创建null array (*-1)
     */
    public static RespArray nullInstance() {
        return new RespArray((List<RespMessage>) null);
    }

    public List<RespMessage> getElements() {
        return elements;
    }

    public int size() {
        return isNull ? 0 : elements.size();
    }

    public RespMessage get(int index) {
        return elements.get(index);
    }

    @Override
    public boolean isNull() {
        return isNull;
    }

    /**
     * 将Array中的所有元素作为字符串提取（常用于解析命令参数）
     */
    public List<String> toArgs() {
        if (isNull) return Collections.emptyList();
        return elements.stream()
                .map(m -> {
                    if (m instanceof RespBulkString bs) {
                        return bs.getContentAsString();
                    }
                    return m.toString();
                })
                .collect(Collectors.toList());
    }

    @Override
    public byte[] encode() {
        if (isNull) {
            return "*-1\r\n".getBytes(StandardCharsets.UTF_8);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("*").append(elements.size()).append("\r\n");
        byte[] header = sb.toString().getBytes(StandardCharsets.UTF_8);

        byte[][] parts = new byte[elements.size()][];
        int totalLen = header.length;
        for (int i = 0; i < elements.size(); i++) {
            parts[i] = elements.get(i).encode();
            totalLen += parts[i].length;
        }

        byte[] result = new byte[totalLen];
        int offset = 0;
        System.arraycopy(header, 0, result, offset, header.length);
        offset += header.length;
        for (byte[] part : parts) {
            System.arraycopy(part, 0, result, offset, part.length);
            offset += part.length;
        }
        return result;
    }

    @Override
    public String toString() {
        if (isNull) return "(nil)";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < elements.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(i + 1) .append(") ").append(elements.get(i).toString());
        }
        return sb.toString();
    }
}
