package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.RespBulkString;
import com.miniredis.protocol.model.RespMessage;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;

import java.util.List;

/**
 * GET命令 - 获取key对应的String值。
 *
 * 格式: GET key
 * 返回: key的值（Bulk String），key不存在返回(nil)
 * 错误: key对应的value不是String类型返回WRONGTYPE错误
 *
 * 时间复杂度: O(1)
 */
public class GetCommand implements Command {

    @Override
    public String name() {
        return "GET";
    }

    @Override
    public int minArgs() {
        return 2;
    }

    @Override
    public RespMessage execute(Database db, List<String> args) {
        String key = args.get(1);
        RedisObject obj = db.get(key);
        if (obj == null) {
            return RespBulkString.nullInstance();
        }
        if (obj.getType() != RedisObject.ObjectType.STRING) {
            return new com.miniredis.protocol.model.RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        }
        return new RespBulkString(obj.getData().toString());
    }
}
