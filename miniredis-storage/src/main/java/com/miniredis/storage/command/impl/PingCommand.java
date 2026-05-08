package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.RespMessage;
import com.miniredis.protocol.model.RespSimpleString;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;

import java.util.List;

/**
 * PING命令 - 测试连接是否存活。
 *
 * 格式: PING [message]
 * 返回: PONG（无参数时）或 message（有参数时）
 *
 * 示例:
 * redis> PING
 * PONG
 * redis> PING hello
 * hello
 */
public class PingCommand implements Command {

    @Override
    public String name() {
        return "PING";
    }

    @Override
    public RespMessage execute(Database db, List<String> args) {
        if (args.size() > 1) {
            return new com.miniredis.protocol.model.RespBulkString(args.get(1));
        }
        return RespSimpleString.PONG;
    }
}
