package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.data.RedisZSet;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class ZAddCommand implements Command {
    @Override public String name() { return "ZADD"; }
    @Override public int minArgs() { return 4; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        String key = args.get(1);
        RedisObject obj = db.get(key);
        RedisZSet zset;
        if (obj == null) {
            zset = new RedisZSet();
            db.put(key, new RedisObject(RedisObject.ObjectType.ZSET, zset));
        } else if (obj.getType() == RedisObject.ObjectType.ZSET) {
            zset = (RedisZSet) obj.getData();
        } else {
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        }
        int added = 0;
        for (int i = 2; i + 1 < args.size(); i += 2) {
            double score = Double.parseDouble(args.get(i));
            added += zset.add(score, args.get(i + 1));
        }
        return new RespInteger(added);
    }
}
