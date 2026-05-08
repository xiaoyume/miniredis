package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisHash;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class HGetCommand implements Command {
    @Override public String name() { return "HGET"; }
    @Override public int minArgs() { return 3; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        RedisObject obj = db.get(args.get(1));
        if (obj == null) return RespBulkString.nullInstance();
        if (obj.getType() != RedisObject.ObjectType.HASH)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        RedisHash hash = (RedisHash) obj.getData();
        String val = hash.get(args.get(2));
        return val == null ? RespBulkString.nullInstance() : new RespBulkString(val);
    }
}
