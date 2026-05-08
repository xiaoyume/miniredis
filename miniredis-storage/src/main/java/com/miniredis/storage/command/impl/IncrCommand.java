package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class IncrCommand implements Command {
    @Override public String name() { return "INCR"; }
    @Override public int minArgs() { return 2; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        return incrBy(db, args.get(1), 1);
    }
    static RespMessage incrBy(Database db, String key, long delta) {
        RedisObject obj = db.get(key);
        if (obj == null) {
            db.put(key, new RedisObject(RedisObject.ObjectType.STRING, String.valueOf(delta)));
            return new RespInteger(delta);
        }
        if (obj.getType() != RedisObject.ObjectType.STRING)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        try {
            long val = Long.parseLong(obj.getData().toString()) + delta;
            obj.setData(String.valueOf(val));
            return new RespInteger(val);
        } catch (NumberFormatException e) {
            return new RespError("ERR value is not an integer or out of range");
        }
    }
}
