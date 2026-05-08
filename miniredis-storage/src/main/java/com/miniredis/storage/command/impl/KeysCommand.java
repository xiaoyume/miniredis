package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class KeysCommand implements Command {
    @Override public String name() { return "KEYS"; }
    @Override public int minArgs() { return 2; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        Set<String> keys = db.keys(args.get(1));
        List<RespMessage> result = new ArrayList<>(keys.size());
        for (String key : keys) {
            result.add(new RespBulkString(key));
        }
        return new RespArray(result);
    }
}
