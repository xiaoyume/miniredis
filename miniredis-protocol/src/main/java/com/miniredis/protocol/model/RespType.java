package com.miniredis.protocol.model;

/**
 * RESP协议类型枚举。
 *
 * Redis使用RESP(REdis Serialization Protocol)作为客户端-服务器通信协议。
 * RESP是一种二进制安全的文本协议，支持五种数据类型：
 *
 * - Simple String: 以'+'开头，用于简单状态回复
 * - Error:         以'-'开头，用于错误回复
 * - Integer:       以':'开头，用于整数回复
 * - Bulk String:   以'$'开头，用于二进制安全的字符串
 * - Array:         以'*'开头，用于命令和批量回复
 */
public enum RespType {

    SIMPLE_STRING('+'),
    ERROR('-'),
    INTEGER(':'),
    BULK_STRING('$'),
    ARRAY('*');

    private final byte prefix;

    RespType(char prefix) {
        this.prefix = (byte) prefix;
    }

    public byte getPrefix() {
        return prefix;
    }

    /**
     * 根据前缀字节查找对应的RESP类型
     */
    public static RespType fromPrefix(byte b) {
        for (RespType type : values()) {
            if (type.prefix == b) {
                return type;
            }
        }
        return null;
    }
}
