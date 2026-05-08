package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class AppendCommand implements Command {
    @Override public String name() { return "APPEND"; }
    @Override public int minArgs() { return 3; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        String key = args.get(1), value = args.get(2);
        RedisObject obj = db.get(key);
        if (obj == null) {
            db.put(key, new RedisObject(RedisObject.ObjectType.STRING, value));
            return new RespInteger(value.length());
        }
        if (obj.getType() != RedisObject.ObjectType.STRING)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        String newVal = obj.getData().toString() + value;
        obj.setData(newVal);
        return new RespInteger(newVal.length());
    }
}
