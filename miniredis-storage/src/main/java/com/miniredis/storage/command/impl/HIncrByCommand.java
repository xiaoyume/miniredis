package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisHash;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class HIncrByCommand implements Command {
    @Override public String name() { return "HINCRBY"; }
    @Override public int minArgs() { return 4; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        String key = args.get(1), field = args.get(2);
        long increment = Long.parseLong(args.get(3));
        RedisObject obj = db.get(key);
        RedisHash hash;
        if (obj == null) {
            hash = new RedisHash();
            db.put(key, new RedisObject(RedisObject.ObjectType.HASH, hash));
        } else if (obj.getType() == RedisObject.ObjectType.HASH) {
            hash = (RedisHash) obj.getData();
        } else {
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        }
        String val = hash.get(field);
        long newVal;
        try {
            newVal = (val == null ? 0 : Long.parseLong(val)) + increment;
        } catch (NumberFormatException e) {
            return new RespError("ERR hash value is not an integer");
        }
        hash.put(field, String.valueOf(newVal));
        return new RespInteger(newVal);
    }
}
