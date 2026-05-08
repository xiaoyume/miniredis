package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class IncrByCommand implements Command {
    @Override public String name() { return "INCRBY"; }
    @Override public int minArgs() { return 3; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        long delta = Long.parseLong(args.get(2));
        return IncrCommand.incrBy(db, args.get(1), delta);
    }
}
