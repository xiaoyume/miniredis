package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisHash;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class HSetCommand implements Command {
    @Override public String name() { return "HSET"; }
    @Override public int minArgs() { return 4; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        String key = args.get(1);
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
        int added = 0;
        for (int i = 2; i + 1 < args.size(); i += 2) {
            boolean isNew = !hash.containsField(args.get(i));
            hash.put(args.get(i), args.get(i + 1));
            if (isNew) added++;
        }
        return new RespInteger(added);
    }
}
