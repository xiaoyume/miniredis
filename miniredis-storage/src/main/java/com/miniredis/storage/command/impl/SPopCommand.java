package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.data.RedisSet;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class SPopCommand implements Command {
    @Override public String name() { return "SPOP"; }
    @Override public int minArgs() { return 2; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        RedisObject obj = db.get(args.get(1));
        if (obj == null) return RespBulkString.nullInstance();
        if (obj.getType() != RedisObject.ObjectType.SET)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        String val = ((RedisSet) obj.getData()).pop();
        return val == null ? RespBulkString.nullInstance() : new RespBulkString(val);
    }
}
