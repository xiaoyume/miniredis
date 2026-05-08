package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class FlushDbCommand implements Command {
    @Override public String name() { return "FLUSHDB"; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        db.flush();
        return RespSimpleString.OK;
    }
}
