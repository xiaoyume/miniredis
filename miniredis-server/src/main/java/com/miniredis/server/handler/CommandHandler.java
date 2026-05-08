package com.miniredis.server.handler;

import com.miniredis.protocol.model.*;
import com.miniredis.storage.command.Command;
import com.miniredis.storage.command.CommandRegistry;
import com.miniredis.storage.engine.Database;
import com.miniredis.server.pubsub.PubSubManager;
import com.miniredis.server.transaction.TransactionContext;

import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

/**
 * 命令处理Handler - Netty Pipeline的核心。
 *
 * 职责：
 * 1. 接收解码后的RespMessage（来自RespDecoderHandler）
 * 2. 解析命令名和参数
 * 3. 处理事务（MULTI/EXEC/DISCARD/WATCH）
 * 4. 处理Pub/Sub（SUBSCRIBE/PUBLISH/UNSUBSCRIBE）
 * 5. 分发到对应的Command实现执行
 * 6. 将执行结果编码为RespMessage返回给客户端
 *
 * 注意：@Sharable标记表示此Handler可以被多个Channel共享。
 * 因为所有状态都在ConnectionContext中按Channel隔离。
 */
@ChannelHandler.Sharable
public class CommandHandler extends SimpleChannelInboundHandler<RespMessage> {

    private static final Logger log = LoggerFactory.getLogger(CommandHandler.class);

    private final CommandRegistry registry;
    private final Database[] databases;
    private final PubSubManager pubSubManager;

    /** 每个连接的上下文（事务、当前数据库等） */
    private final Map<ChannelHandlerContext, ConnectionContext> contexts =
            new java.util.concurrent.ConcurrentHashMap<>();

    public CommandHandler(CommandRegistry registry, Database[] databases, PubSubManager pubSubManager) {
        this.registry = registry;
        this.databases = databases;
        this.pubSubManager = pubSubManager;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, RespMessage msg) {
        // PubSub模式下，只处理SUBSCRIBE/UNSUBSCRIBE/PING/QUIT
        ConnectionContext cctx = getContext(ctx);
        if (pubSubManager.isSubscribed(ctx.channel())) {
            handlePubSubCommand(ctx, msg, cctx);
            return;
        }

        // 解析命令
        if (!(msg instanceof RespArray array) || array.size() == 0) {
            ctx.writeAndFlush(new RespError("ERR protocol error"));
            return;
        }

        List<String> args = array.toArgs();
        String cmdName = args.get(0).toUpperCase();

        // 事务命令特殊处理
        switch (cmdName) {
            case "MULTI" -> { handleMulti(ctx, cctx); return; }
            case "EXEC" -> { handleExec(ctx, cctx); return; }
            case "DISCARD" -> { handleDiscard(ctx, cctx); return; }
            case "WATCH" -> { handleWatch(ctx, args, cctx); return; }
        }

        // PubSub命令特殊处理
        if ("SUBSCRIBE".equals(cmdName)) { handleSubscribe(ctx, args, cctx); return; }
        if ("UNSUBSCRIBE".equals(cmdName)) { handleUnsubscribe(ctx, args, cctx); return; }
        if ("PUBLISH".equals(cmdName)) { handlePublish(ctx, args); return; }

        // 事务队列模式：命令入队
        if (cctx.transaction().isQueuing()) {
            Command command = registry.get(cmdName);
            if (command == null) {
                cctx.transaction().enqueue(null, args);
                ctx.writeAndFlush(new RespError("ERR unknown command '" + cmdName + "'"));
            } else {
                cctx.transaction().enqueue(command, args);
                ctx.writeAndFlush(new RespSimpleString("QUEUED"));
            }
            return;
        }

        // 正常执行命令
        executeCommand(ctx, cmdName, args, cctx);
    }

    private void executeCommand(ChannelHandlerContext ctx, String cmdName, List<String> args, ConnectionContext cctx) {
        Command command = registry.get(cmdName);
        if (command == null) {
            ctx.writeAndFlush(new RespError("ERR unknown command '" + cmdName + "'"));
            return;
        }

        if (args.size() < command.minArgs()) {
            ctx.writeAndFlush(new RespError("ERR wrong number of arguments for '" + cmdName + "' command"));
            return;
        }

        try {
            Database db = databases[cctx.getDbIndex()];
            RespMessage result = command.execute(db, args);
            ctx.writeAndFlush(result);
        } catch (Exception e) {
            log.error("Error executing command: {}", cmdName, e);
            ctx.writeAndFlush(new RespError("ERR " + e.getMessage()));
        }
    }

    // ===== 事务处理 =====

    private void handleMulti(ChannelHandlerContext ctx, ConnectionContext cctx) {
        if (cctx.transaction().isQueuing()) {
            ctx.writeAndFlush(new RespError("ERR MULTI calls cannot be nested"));
            return;
        }
        cctx.transaction().multi();
        ctx.writeAndFlush(RespSimpleString.OK);
    }

    private void handleExec(ChannelHandlerContext ctx, ConnectionContext cctx) {
        TransactionContext txn = cctx.transaction();
        if (!txn.isQueuing()) {
            ctx.writeAndFlush(new RespError("ERR EXEC without MULTI"));
            return;
        }

        List<RespMessage> results = txn.exec(databases[cctx.getDbIndex()]);
        ctx.writeAndFlush(new RespArray(results));
    }

    private void handleDiscard(ChannelHandlerContext ctx, ConnectionContext cctx) {
        if (!cctx.transaction().isQueuing()) {
            ctx.writeAndFlush(new RespError("ERR DISCARD without MULTI"));
            return;
        }
        cctx.transaction().discard();
        ctx.writeAndFlush(RespSimpleString.OK);
    }

    private void handleWatch(ChannelHandlerContext ctx, List<String> args, ConnectionContext cctx) {
        if (cctx.transaction().isQueuing()) {
            ctx.writeAndFlush(new RespError("ERR WATCH inside MULTI is not allowed"));
            return;
        }
        for (int i = 1; i < args.size(); i++) {
            cctx.transaction().watch(args.get(i), 0);
        }
        ctx.writeAndFlush(RespSimpleString.OK);
    }

    // ===== PubSub处理 =====

    private void handleSubscribe(ChannelHandlerContext ctx, List<String> args, ConnectionContext cctx) {
        String[] channels = args.subList(1, args.size()).toArray(new String[0]);
        List<RespMessage> responses = pubSubManager.subscribe(ctx.channel(), channels);
        for (RespMessage resp : responses) {
            ctx.writeAndFlush(resp);
        }
    }

    private void handleUnsubscribe(ChannelHandlerContext ctx, List<String> args, ConnectionContext cctx) {
        String[] channels = args.size() > 1
                ? args.subList(1, args.size()).toArray(new String[0])
                : new String[0];
        List<RespMessage> responses = pubSubManager.unsubscribe(ctx.channel(), channels);
        for (RespMessage resp : responses) {
            ctx.writeAndFlush(resp);
        }
    }

    private void handlePublish(ChannelHandlerContext ctx, List<String> args) {
        String channel = args.get(1);
        String message = args.get(2);
        int receivers = pubSubManager.publish(channel, message);
        ctx.writeAndFlush(new RespInteger(receivers));
    }

    private void handlePubSubCommand(ChannelHandlerContext ctx, RespMessage msg, ConnectionContext cctx) {
        if (!(msg instanceof RespArray array) || array.size() == 0) {
            ctx.writeAndFlush(new RespError("ERR protocol error"));
            return;
        }
        List<String> args = array.toArgs();
        String cmdName = args.get(0).toUpperCase();

        switch (cmdName) {
            case "SUBSCRIBE" -> handleSubscribe(ctx, args, cctx);
            case "UNSUBSCRIBE" -> handleUnsubscribe(ctx, args, cctx);
            case "PING" -> ctx.writeAndFlush(RespSimpleString.PONG);
            case "QUIT" -> ctx.close();
            default -> ctx.writeAndFlush(
                    new RespError("ERR only (P)SUBSCRIBE / (P)UNSUBSCRIBE / PING / QUIT allowed in this context"));
        }
    }

    private ConnectionContext getContext(ChannelHandlerContext ctx) {
        return contexts.computeIfAbsent(ctx, k -> new ConnectionContext());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        contexts.remove(ctx);
        pubSubManager.onChannelInactive(ctx.channel());
        ctx.fireChannelInactive();
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("Channel exception: {}", ctx.channel().remoteAddress(), cause);
        ctx.close();
    }
}
