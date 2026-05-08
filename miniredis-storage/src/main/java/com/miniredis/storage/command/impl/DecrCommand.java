package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class DecrCommand implements Command {
    @Override public String name() { return "DECR"; }
    @Override public int minArgs() { return 2; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        return IncrCommand.incrBy(db, args.get(1), -1);
    }
}
