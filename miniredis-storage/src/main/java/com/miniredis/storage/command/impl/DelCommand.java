package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.RespInteger;
import com.miniredis.protocol.model.RespMessage;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;

import java.util.List;

/**
 * DEL命令 - 删除一个或多个key。
 * 格式: DEL key [key ...]
 * 返回: 被删除的key数量
 * 时间复杂度: O(N)，N为key数量
 */
public class DelCommand implements Command {

    @Override
    public String name() { return "DEL"; }

    @Override
    public int minArgs() { return 2; }

    @Override
    public boolean isWriteCommand() { return true; }

    @Override
    public RespMessage execute(Database db, List<String> args) {
        long count = db.delete(args.subList(1, args.size()));
        return new RespInteger(count);
    }
}
