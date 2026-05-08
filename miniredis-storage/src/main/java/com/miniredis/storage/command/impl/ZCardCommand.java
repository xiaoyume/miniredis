package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.data.RedisZSet;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class ZCardCommand implements Command {
    @Override public String name() { return "ZCARD"; }
    @Override public int minArgs() { return 2; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        RedisObject obj = db.get(args.get(1));
        if (obj == null) return new RespInteger(0);
        if (obj.getType() != RedisObject.ObjectType.ZSET)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        return new RespInteger(((RedisZSet) obj.getData()).size());
    }
}
