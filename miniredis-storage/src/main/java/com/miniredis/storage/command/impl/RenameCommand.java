package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.data.RedisObject;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class RenameCommand implements Command {
    @Override public String name() { return "RENAME"; }
    @Override public int minArgs() { return 3; }
    @Override public boolean isWriteCommand() { return true; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        String src = args.get(1), dst = args.get(2);
        RedisObject obj = db.get(src);
        if (obj == null) return new RespError("ERR no such key");
        db.put(dst, obj);
        db.delete(src);
        return RespSimpleString.OK;
    }
}
