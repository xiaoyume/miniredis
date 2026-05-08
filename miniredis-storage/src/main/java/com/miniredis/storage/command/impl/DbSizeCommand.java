package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class DbSizeCommand implements Command {
    @Override public String name() { return "DBSIZE"; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        return new RespInteger(db.size());
    }
}
