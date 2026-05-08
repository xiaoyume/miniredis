package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.ArrayList;
import java.util.List;

public class MGetCommand implements Command {
    @Override public String name() { return "MGET"; }
    @Override public int minArgs() { return 2; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        List<RespMessage> result = new ArrayList<>(args.size() - 1);
        for (int i = 1; i < args.size(); i++) {
            RedisObject obj = db.get(args.get(i));
            if (obj != null && obj.getType() == RedisObject.ObjectType.STRING) {
                result.add(new RespBulkString(obj.getData().toString()));
            } else {
                result.add(RespBulkString.nullInstance());
            }
        }
        return new RespArray(result);
    }
}
