package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.data.RedisZSet;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class ZRankCommand implements Command {
    @Override public String name() { return "ZRANK"; }
    @Override public int minArgs() { return 3; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        RedisObject obj = db.get(args.get(1));
        if (obj == null) return RespBulkString.nullInstance();
        if (obj.getType() != RedisObject.ObjectType.ZSET)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        long rank = ((RedisZSet) obj.getData()).getRank(args.get(2));
        return rank == -1 ? RespBulkString.nullInstance() : new RespInteger(rank);
    }
}
