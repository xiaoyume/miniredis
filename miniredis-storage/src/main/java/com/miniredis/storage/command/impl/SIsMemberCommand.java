package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.data.RedisSet;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class SIsMemberCommand implements Command {
    @Override public String name() { return "SISMEMBER"; }
    @Override public int minArgs() { return 3; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        RedisObject obj = db.get(args.get(1));
        if (obj == null) return new RespInteger(0);
        if (obj.getType() != RedisObject.ObjectType.SET)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        return new RespInteger(((RedisSet) obj.getData()).isMember(args.get(2)) ? 1 : 0);
    }
}
