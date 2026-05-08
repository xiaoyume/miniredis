package com.miniredis.storage.command;

import com.miniredis.storage.command.impl.*;

/**
 * 命令注册工具类。
 * 集中注册所有Redis命令到CommandRegistry。
 */
public class Commands {

    public static CommandRegistry createRegistry() {
        CommandRegistry registry = new CommandRegistry();

        // ===== String 命令 =====
        registry.register(new GetCommand());
        registry.register(new SetCommand());
        registry.register(new AppendCommand());
        registry.register(new StrlenCommand());
        registry.register(new IncrCommand());
        registry.register(new DecrCommand());
        registry.register(new IncrByCommand());
        registry.register(new MGetCommand());
        registry.register(new MSetCommand());

        // ===== Key 命令 =====
        registry.register(new DelCommand());
        registry.register(new ExistsCommand());
        registry.register(new KeysCommand());
        registry.register(new TypeCommand());
        registry.register(new RenameCommand());
        registry.register(new ExpireCommand());
        registry.register(new ExpireAtCommand());
        registry.register(new TtlCommand());
        registry.register(new PersistCommand());

        // ===== Hash 命令 =====
        registry.register(new HSetCommand());
        registry.register(new HGetCommand());
        registry.register(new HDelCommand());
        registry.register(new HExistsCommand());
        registry.register(new HGetAllCommand());
        registry.register(new HKeysCommand());
        registry.register(new HValsCommand());
        registry.register(new HLenCommand());
        registry.register(new HMSetCommand());
        registry.register(new HMGetCommand());
        registry.register(new HIncrByCommand());

        // ===== List 命令 =====
        registry.register(new LPushCommand());
        registry.register(new RPushCommand());
        registry.register(new LPopCommand());
        registry.register(new RPopCommand());
        registry.register(new LLenCommand());
        registry.register(new LRangeCommand());
        registry.register(new LIndexCommand());

        // ===== Set 命令 =====
        registry.register(new SAddCommand());
        registry.register(new SRemCommand());
        registry.register(new SIsMemberCommand());
        registry.register(new SMembersCommand());
        registry.register(new SCardCommand());
        registry.register(new SPopCommand());

        // ===== ZSet 命令 =====
        registry.register(new ZAddCommand());
        registry.register(new ZRemCommand());
        registry.register(new ZScoreCommand());
        registry.register(new ZRankCommand());
        registry.register(new ZRangeCommand());
        registry.register(new ZCardCommand());

        // ===== Server 命令 =====
        registry.register(new PingCommand());
        registry.register(new EchoCommand());
        registry.register(new DbSizeCommand());
        registry.register(new FlushDbCommand());
        registry.register(new SelectCommand());
        registry.register(new InfoCommand());

        // ===== PubSub 命令 =====
        registry.register(new PublishCommand());
        registry.register(new SubscribeCommand());
        registry.register(new UnsubscribeCommand());

        // ===== Transaction 命令 =====
        registry.register(new MultiCommand());
        registry.register(new ExecCommand());
        registry.register(new DiscardCommand());
        registry.register(new WatchCommand());

        return registry;
    }
}
