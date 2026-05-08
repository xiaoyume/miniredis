package com.miniredis.server.netty;

import com.miniredis.protocol.decoder.RespDecoderHandler;
import com.miniredis.protocol.encoder.RespEncoderHandler;
import com.miniredis.server.handler.CommandHandler;

import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;

/**
 * Netty Channel初始化器。
 *
 * 配置Pipeline：
 * TCP字节流 -> RespDecoderHandler -> CommandHandler -> RespEncoderHandler -> TCP字节流
 *
 * Pipeline是Netty的核心概念，数据像流水线一样经过各个Handler处理：
 * 1. 入站(Inbound): TCP字节 -> RESP解码 -> 命令执行
 * 2. 出站(Outbound): RESP编码 -> TCP字节
 */
public class MiniRedisChannelInitializer extends ChannelInitializer<SocketChannel> {

    private final CommandHandler commandHandler;

    public MiniRedisChannelInitializer(CommandHandler commandHandler) {
        this.commandHandler = commandHandler;
    }

    @Override
    protected void initChannel(SocketChannel ch) {
        ChannelPipeline pipeline = ch.pipeline();

        // 入站：字节流 -> RESP消息
        pipeline.addLast("resp-decoder", new RespDecoderHandler());

        // 出站：RESP消息 -> 字节流
        pipeline.addLast("resp-encoder", new RespEncoderHandler());

        // 入站：命令处理（Sharable，所有Channel共享同一个实例）
        pipeline.addLast("command-handler", commandHandler);
    }
}
