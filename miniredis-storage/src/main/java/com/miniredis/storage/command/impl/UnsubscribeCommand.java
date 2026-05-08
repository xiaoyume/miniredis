package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

/**
 * UNSUBSCRIBE命令 - 取消订阅。
 * 实际执行由Server层的PubSubManager处理。
 */
public class UnsubscribeCommand implements Command {
    @Override public String name() { return "UNSUBSCRIBE"; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        return RespSimpleString.OK;
    }
}
