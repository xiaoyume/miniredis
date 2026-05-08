package com.miniredis.storage.command.impl;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.engine.Database;
import java.util.List;

/**
 * PUBLISH命令 - 发布消息到频道。
 * 实际执行由Server层的PubSubManager处理。
 * 这里只做参数校验，返回占位值。
 */
public class PublishCommand implements Command {
    @Override public String name() { return "PUBLISH"; }
    @Override public int minArgs() { return 3; }
    @Override
    public RespMessage execute(Database db, List<String> args) {
        return new RespInteger(0);
    }
}
