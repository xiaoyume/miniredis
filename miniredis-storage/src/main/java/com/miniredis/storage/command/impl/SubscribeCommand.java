package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

/**
 * SUBSCRIBE命令 - 订阅频道。
 * 实际执行由Server层的PubSubManager处理。
 */
public class SubscribeCommand implements Command {
    @Override public String name() { return "SUBSCRIBE"; }
    @Override public int minArgs() { return 2; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        return RespSimpleString.OK;
    }
}
