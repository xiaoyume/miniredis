package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.RespMessage;
import com.miniredis.protocol.model.RespSimpleString;
import com.miniredis.protocol.model.RespBulkString;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;

import java.util.List;

/**
 * SET命令 - 设置key的String值。
 *
 * 格式: SET key value [EX seconds] [PX milliseconds] [NX|XX]
 * - EX: 设置过期时间（秒）
 * - PX: 设置过期时间（毫秒）
 * - NX: 仅当key不存在时设置
 * - XX: 仅当key已存在时设置
 *
 * 返回: OK（成功），nil（NX/XX条件不满足）
 *
 * 时间复杂度: O(1)
 */
public class SetCommand implements Command {

    @Override
    public String name() {
        return "SET";
    }

    @Override
    public int minArgs() {
        return 3;
    }

    @Override
    public boolean isWriteCommand() {
        return true;
    }

    @Override
    public RespMessage execute(Database db, List<String> args) {
        String key = args.get(1);
        String value = args.get(2);

        // 解析可选参数
        Long expireMs = null;
        boolean nx = false; // 仅当不存在时设置
        boolean xx = false; // 仅当存在时设置

        for (int i = 3; i < args.size(); i++) {
            String opt = args.get(i).toUpperCase();
            switch (opt) {
                case "EX" -> {
                    if (i + 1 >= args.size()) {
                        return new com.miniredis.protocol.model.RespError("ERR syntax error");
                    }
                    long seconds = Long.parseLong(args.get(++i));
                    if (seconds <= 0) {
                        return new com.miniredis.protocol.model.RespError("ERR invalid expire time in 'set' command");
                    }
                    expireMs = seconds * 1000;
                }
                case "PX" -> {
                    if (i + 1 >= args.size()) {
                        return new com.miniredis.protocol.model.RespError("ERR syntax error");
                    }
                    expireMs = Long.parseLong(args.get(++i));
                    if (expireMs <= 0) {
                        return new com.miniredis.protocol.model.RespError("ERR invalid expire time in 'set' command");
                    }
                }
                case "NX" -> nx = true;
                case "XX" -> xx = true;
                default -> {
                    return new com.miniredis.protocol.model.RespError("ERR syntax error");
                }
            }
        }

        // NX/XX条件检查
        boolean exists = db.exists(key);
        if (nx && exists) return RespBulkString.nullInstance();
        if (xx && !exists) return RespBulkString.nullInstance();

        // 设置值
        RedisObject obj = new RedisObject(RedisObject.ObjectType.STRING, value);
        db.put(key, obj);

        // 设置过期时间
        if (expireMs != null) {
            db.setExpire(key, System.currentTimeMillis() + expireMs);
        }

        return RespSimpleString.OK;
    }
}
