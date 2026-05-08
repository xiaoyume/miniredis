package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.data.RedisZSet;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class ZScoreCommand implements Command {
    @Override public String name() { return "ZSCORE"; }
    @Override public int minArgs() { return 3; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        RedisObject obj = db.get(args.get(1));
        if (obj == null) return RespBulkString.nullInstance();
        if (obj.getType() != RedisObject.ObjectType.ZSET)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        Double score = ((RedisZSet) obj.getData()).getScore(args.get(2));
        return score == null ? RespBulkString.nullInstance() : new RespBulkString(String.valueOf(score));
    }
}
