package com.miniredis.storage.command;

import com.miniredis.protocol.model.RespMessage;
import com.miniredis.storage.engine.Database;

import java.util.List;

/**
 * Redis命令接口。
 *
 * 所有Redis命令都实现此接口，遵循统一的执行模型：
 * 1. 参数校验
 * 2. 从Database读取/写入数据
 * 3. 返回RespMessage响应
 *
 * 命令分类（对应Redis的命令分组）：
 * - STRING: GET, SET, INCR, APPEND...
 * - HASH: HGET, HSET, HDEL...
 * - LIST: LPUSH, RPUSH, LRANGE...
 * - SET: SADD, SREM, SMEMBERS...
 * - ZSET: ZADD, ZRANGE, ZRANK...
 * - KEY: DEL, EXISTS, KEYS, EXPIRE, TTL...
 * - SERVER: PING, INFO, FLUSHDB...
 * - TRANSACTION: MULTI, EXEC, DISCARD, WATCH...
 * - PUBSUB: SUBSCRIBE, PUBLISH...
 */
public interface Command {

    /**
     * 执行命令
     *
     * @param db   当前数据库
     * @param args 命令参数（第一个元素为命令名）
     * @return RESP格式的响应
     */
    RespMessage execute(Database db, List<String> args);

    /**
     * 命令名称（大写）
     */
    String name();

    /**
     * 参数最少个数（包含命令名本身）
     */
    default int minArgs() {
        return 1;
    }

    /**
     * 是否为写命令（用于主从复制标记）
     */
    default boolean isWriteCommand() {
        return false;
    }
}
