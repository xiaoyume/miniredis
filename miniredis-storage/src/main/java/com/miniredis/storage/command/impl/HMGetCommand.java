package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisHash;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.*;

public class HMGetCommand implements Command {
    @Override public String name() { return "HMGET"; }
    @Override public int minArgs() { return 3; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        RedisObject obj = db.get(args.get(1));
        RedisHash hash = (obj != null && obj.getType() == RedisObject.ObjectType.HASH) ? (RedisHash) obj.getData() : null;
        List<RespMessage> result = new ArrayList<>();
        for (int i = 2; i < args.size(); i++) {
            String val = hash != null ? hash.get(args.get(i)) : null;
            result.add(val == null ? RespBulkString.nullInstance() : new RespBulkString(val));
        }
        return new RespArray(result);
    }
}
