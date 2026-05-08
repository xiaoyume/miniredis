package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.QuickList;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LRangeCommand implements Command {
    @Override public String name() { return "LRANGE"; }
    @Override public int minArgs() { return 4; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        RedisObject obj = db.get(args.get(1));
        if (obj == null) return new RespArray(Collections.emptyList());
        if (obj.getType() != RedisObject.ObjectType.LIST)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        int start = Integer.parseInt(args.get(2));
        int stop = Integer.parseInt(args.get(3));
        List<String> range = ((QuickList) obj.getData()).range(start, stop);
        List<RespMessage> result = new ArrayList<>(range.size());
        for (String s : range) result.add(new RespBulkString(s));
        return new RespArray(result);
    }
}
