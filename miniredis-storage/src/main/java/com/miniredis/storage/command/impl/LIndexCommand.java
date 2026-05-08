package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.QuickList;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class LIndexCommand implements Command {
    @Override public String name() { return "LINDEX"; }
    @Override public int minArgs() { return 3; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        RedisObject obj = db.get(args.get(1));
        if (obj == null) return RespBulkString.nullInstance();
        if (obj.getType() != RedisObject.ObjectType.LIST)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        int index = Integer.parseInt(args.get(2));
        String val = ((QuickList) obj.getData()).get(index);
        return val == null ? RespBulkString.nullInstance() : new RespBulkString(val);
    }
}
