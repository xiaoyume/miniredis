package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.QuickList;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class RPushCommand implements Command {
    @Override public String name() { return "RPUSH"; }
    @Override public int minArgs() { return 3; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        String key = args.get(1);
        RedisObject obj = db.get(key);
        QuickList ql;
        if (obj == null) {
            ql = new QuickList();
            db.put(key, new RedisObject(RedisObject.ObjectType.LIST, ql));
        } else if (obj.getType() == RedisObject.ObjectType.LIST) {
            ql = (QuickList) obj.getData();
        } else {
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        }
        for (int i = 2; i < args.size(); i++) {
            ql.rpush(args.get(i));
        }
        return new RespInteger(ql.size());
    }
}
