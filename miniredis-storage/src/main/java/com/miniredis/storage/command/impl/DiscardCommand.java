package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class DiscardCommand implements Command {
    @Override public String name() { return "DISCARD"; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        return RespSimpleString.OK;
    }
}
