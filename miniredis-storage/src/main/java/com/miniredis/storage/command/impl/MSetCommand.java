package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class MSetCommand implements Command {
    @Override public String name() { return "MSET"; }
    @Override public int minArgs() { return 3; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        if ((args.size() - 1) % 2 != 0)
            return new RespError("ERR wrong number of arguments for 'mset' command");
        for (int i = 1; i < args.size(); i += 2) {
            db.put(args.get(i), new RedisObject(RedisObject.ObjectType.STRING, args.get(i + 1)));
        }
        return RespSimpleString.OK;
    }
}
