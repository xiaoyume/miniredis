package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisHash;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.*;

public class HGetAllCommand implements Command {
    @Override public String name() { return "HGETALL"; }
    @Override public int minArgs() { return 2; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        RedisObject obj = db.get(args.get(1));
        if (obj == null) return new RespArray(Collections.emptyList());
        if (obj.getType() != RedisObject.ObjectType.HASH)
            return new RespError("WRONGTYPE Operation against a key holding the wrong kind of value");
        RedisHash hash = (RedisHash) obj.getData();
        List<RespMessage> result = new ArrayList<>();
        for (String field : hash.fields()) {
            result.add(new RespBulkString(field));
            result.add(new RespBulkString(hash.get(field)));
        }
        return new RespArray(result);
    }
}
