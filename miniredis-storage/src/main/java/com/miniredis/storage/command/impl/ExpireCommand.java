package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class ExpireCommand implements Command {
    @Override public String name() { return "EXPIRE"; }
    @Override public int minArgs() { return 3; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        String key = args.get(1);
        long seconds = Long.parseLong(args.get(2));
        if (seconds <= 0) return new RespError("ERR invalid expire time");
        boolean result = db.setExpire(key, System.currentTimeMillis() + seconds * 1000);
        return new RespInteger(result ? 1 : 0);
    }
}
