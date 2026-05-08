package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisHash;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class HExistsCommand implements Command {
    @Override public String name() { return "HEXISTS"; }
    @Override public int minArgs() { return 3; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        RedisObject obj = db.get(args.get(1));
        if (obj == null) return new RespInteger(0);
        if (obj.getType() != RedisObject.ObjectType.HASH)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        return new RespInteger(((RedisHash) obj.getData()).containsField(args.get(2)) ? 1 : 0);
    }
}
