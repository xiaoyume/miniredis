package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.data.RedisSet;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class SAddCommand implements Command {
    @Override public String name() { return "SADD"; }
    @Override public int minArgs() { return 3; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        String key = args.get(1);
        RedisObject obj = db.get(key);
        RedisSet set;
        if (obj == null) {
            set = new RedisSet();
            db.put(key, new RedisObject(RedisObject.ObjectType.SET, set));
        } else if (obj.getType() == RedisObject.ObjectType.SET) {
            set = (RedisSet) obj.getData();
        } else {
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        }
        int added = 0;
        for (int i = 2; i < args.size(); i++) {
            added += set.add(args.get(i));
        }
        return new RespInteger(added);
    }
}
