package com.miniredis.server.netty;

import com.miniredis.core.config.ServerConfig;
import com.miniredis.storage.command.CommandRegistry;
import com.miniredis.storage.command.Commands;
import com.miniredis.storage.engine.Database;
import com.miniredis.storage.expire.ExpireManager;
import com.miniredis.server.handler.CommandHandler;
import com.miniredis.server.pubsub.PubSubManager;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * MiniRedis TCP服务器 - 基于Netty实现。
 *
 * 线程模型（Reactor模式）：
 *
 * Boss EventLoopGroup (1个线程)
 *   └── 负责接收新连接（Accept事件）
 *   └── 将新连接注册到Worker EventLoopGroup
 *
 * Worker EventLoopGroup (CPU核数个线程)
 *   └── 每个线程负责一组连接的IO读写
 *   └── 解码RESP协议
 *   └── 调用CommandHandler执行命令
 *
 * 为什么Redis快？
 * 1. 单线程模型避免了锁竞争和上下文切换（Redis原版）
 * 2. IO多路复用（epoll/kqueue）同时处理大量连接
 * 3. 内存操作，无磁盘IO（命令执行阶段）
 * 4. 高效的数据结构（跳表、哈希表、压缩列表等）
 * 5. 通信协议简单高效（RESP）
 *
 * 本实现使用Netty的多线程模型，命令执行在Worker线程中完成。
 * 生产级Redis 6.0+引入了多线程IO，但命令执行仍是单线程。
 */
public class MiniRedisServer {

    private static final Logger log = LoggerFactory.getLogger(MiniRedisServer.class);

    private final ServerConfig config;
    private final Database[] databases;
    private final CommandRegistry commandRegistry;
    private final PubSubManager pubSubManager;
    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;

    public MiniRedisServer(ServerConfig config) {
        this.config = config;
        this.commandRegistry = Commands.createRegistry();
        this.pubSubManager = new PubSubManager();

        // 初始化数据库数组
        this.databases = new Database[config.getDatabases()];
        for (int i = 0; i < config.getDatabases(); i++) {
            ExpireManager expireManager = new ExpireManager();
            Database db = new Database(i, expireManager);
            databases[i] = db;
            expireManager.start(db);
        }

        log.info("MiniRedis initialized with {} databases", config.getDatabases());
    }

    /**
     * 启动服务器
     */
    public void start() throws InterruptedException {
        bossGroup = new NioEventLoopGroup(config.getBossThreads());
        workerGroup = new NioEventLoopGroup(config.getWorkerThreads());

        CommandHandler commandHandler = new CommandHandler(commandRegistry, databases, pubSubManager);

        ServerBootstrap bootstrap = new ServerBootstrap();
        bootstrap.group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .option(ChannelOption.SO_BACKLOG, 128)
                .childOption(ChannelOption.SO_KEEPALIVE, true)
                .childOption(ChannelOption.TCP_NODELAY, true)
                .childHandler(new MiniRedisChannelInitializer(commandHandler));

        ChannelFuture future = bootstrap.bind(config.getPort()).sync();
        serverChannel = future.channel();

        log.info("MiniRedis server started on port {}", config.getPort());
        log.info("Ready to accept connections");
    }

    /**
     * 阻塞等待服务器关闭
     */
    public void awaitShutdown() {
        try {
            serverChannel.closeFuture().sync();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 关闭服务器
     */
    public void shutdown() {
        log.info("Shutting down MiniRedis server...");

        // 关闭过期管理器
        for (Database db : databases) {
            db.getExpireManager().shutdown();
        }

        // 关闭Netty线程组
        if (bossGroup != null) bossGroup.shutdownGracefully();
        if (workerGroup != null) workerGroup.shutdownGracefully();

        log.info("MiniRedis server stopped");
    }

    public Database[] getDatabases() { return databases; }
    public CommandRegistry getCommandRegistry() { return commandRegistry; }
    public PubSubManager getPubSubManager() { return pubSubManager; }

    /**
     * 服务器入口
     */
    public static void main(String[] args) throws Exception {
        ServerConfig config = ServerConfig.builder()
                .port(args.length > 0 ? Integer.parseInt(args[0]) : 6379)
                .build();

        MiniRedisServer server = new MiniRedisServer(config);

        // 优雅关闭
        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdown));

        server.start();
        server.awaitShutdown();
    }
}
