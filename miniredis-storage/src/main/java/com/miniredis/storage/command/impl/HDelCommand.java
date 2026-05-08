package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisHash;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class HDelCommand implements Command {
    @Override public String name() { return "HDEL"; }
    @Override public int minArgs() { return 3; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        RedisObject obj = db.get(args.get(1));
        if (obj == null) return new RespInteger(0);
        if (obj.getType() != RedisObject.ObjectType.HASH)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        RedisHash hash = (RedisHash) obj.getData();
        int deleted = 0;
        for (int i = 2; i < args.size(); i++) {
            if (hash.remove(args.get(i))) deleted++;
        }
        return new RespInteger(deleted);
    }
}
