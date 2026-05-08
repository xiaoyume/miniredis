package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class TtlCommand implements Command {
    @Override public String name() { return "TTL"; }
    @Override public int minArgs() { return 2; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        long ttl = db.getTtl(args.get(1));
        if (ttl == -2) return new RespInteger(-2); // key不存在
        if (ttl == -1) return new RespInteger(-1); // 永不过期
        return new RespInteger(ttl / 1000); // 转换为秒
    }
}
