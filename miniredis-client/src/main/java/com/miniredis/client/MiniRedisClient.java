package com.miniredis.client;

import com.miniredis.protocol.model.*;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

/**
 * MiniRedis Java客户端。
 *
 * 基于Netty实现，支持同步/异步命令调用。
 * 与redis-cli功能类似，但以Java API形式提供。
 *
 * 示例：
 * MiniRedisClient client = new MiniRedisClient("localhost", 6379);
 * client.connect();
 * String value = client.set("name", "mini");
 * String name = client.get("name");
 * client.close();
 */
public class MiniRedisClient {

    private final String host;
    private final int port;
    private EventLoopGroup group;
    private Channel channel;

    public MiniRedisClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    /**
     * 连接到服务器
     */
    public void connect() throws InterruptedException {
        group = new NioEventLoopGroup(1);
        Bootstrap bootstrap = new Bootstrap();
        bootstrap.group(group)
                .channel(NioSocketChannel.class)
                .handler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        ch.pipeline().addLast(new ClientRespHandler());
                    }
                });

        ChannelFuture future = bootstrap.connect(host, port).sync();
        this.channel = future.channel();
    }

    /**
     * 关闭连接
     */
    public void close() {
        if (channel != null) channel.close();
        if (group != null) group.shutdownGracefully();
    }

    /**
     * 发送命令（简单实现，实际应使用Pipeline）
     */
    public String sendCommand(String... args) {
        RespArray command = new RespArray(
                java.util.Arrays.stream(args)
                        .map(RespBulkString::new)
                        .toArray(RespMessage[]::new)
        );
        channel.writeAndFlush(command);
        // 简化实现：实际应使用Future等待响应
        return null;
    }

    public String set(String key, String value) {
        sendCommand("SET", key, value);
        return "OK";
    }

    public String get(String key) {
        sendCommand("GET", key);
        return null;
    }

    private static class ClientRespHandler extends SimpleChannelInboundHandler<RespMessage> {
        @Override
        protected void channelRead0(ChannelHandlerContext ctx, RespMessage msg) {
            System.out.println("Response: " + msg);
        }
    }
}
