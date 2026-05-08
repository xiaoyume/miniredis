package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

public class InfoCommand implements Command {
    @Override public String name() { return "INFO"; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        String info = "# Server\r\nredis_version:miniredis-1.0.0\r\n"
                + "# Clients\r\nconnected_clients:1\r\n"
                + "# Memory\r\nused_memory:0\r\n"
                + "# Stats\r\ntotal_connections_received:1\r\ntotal_commands_processed:0\r\n"
                + "# Keyspace\r\ndb0:keys=" + db.size() + ",expires=0\r\n";
        return new RespBulkString(info);
    }
}
