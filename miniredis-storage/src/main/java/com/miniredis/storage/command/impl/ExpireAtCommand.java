package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class ExpireAtCommand implements Command {
    @Override public String name() { return "EXPIREAT"; }
    @Override public int minArgs() { return 3; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        long timestamp = Long.parseLong(args.get(2));
        boolean result = db.setExpire(args.get(1), timestamp * 1000);
        return new RespInteger(result ? 1 : 0);
    }
}
