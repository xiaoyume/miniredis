package com.miniredis.protocol.encoder;

import com.miniredis.protocol.model.RespMessage;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;

/**
 * Netty出站编码Handler。
 *
 * 将RespMessage对象编码为RESP协议字节流发送给客户端。
 *
 * Pipeline位置: RespMessage -> [RespEncoderHandler] -> TCP ByteBuf
 */
public class RespEncoderHandler extends MessageToByteEncoder<RespMessage> {

    @Override
    protected void encode(ChannelHandlerContext ctx, RespMessage msg, ByteBuf out) {
        byte[] bytes = msg.encode();
        out.writeBytes(bytes);
    }
}
