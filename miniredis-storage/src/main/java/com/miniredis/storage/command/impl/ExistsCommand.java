package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.RespInteger;
import com.miniredis.protocol.model.RespMessage;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class ExistsCommand implements Command {
    @Override public String name() { return "EXISTS"; }
    @Override public int minArgs() { return 2; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        long count = 0;
        for (int i = 1; i < args.size(); i++) {
            if (db.exists(args.get(i))) count++;
        }
        return new RespInteger(count);
    }
}
