package com.miniredis.server.pubsub;

import io.netty.channel.Channel;
import com.miniredis.protocol.model.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 发布订阅管理器。
 *
 * 实现Redis的Pub/Sub机制：
 * - SUBSCRIBE: 订阅一个或多个频道
 * - UNSUBSCRIBE: 取消订阅
 * - PUBLISH: 向频道发布消息，所有订阅者都会收到
 *
 * 核心数据结构：
 * - channels: channel -> 订阅该频道的Channel列表
 * - subscriptions: Channel -> 该连接订阅的频道集合
 *
 * 消息格式（发送给订阅者的RESP Array）：
 * *3\r\n$9\r\nsubscribe\r\n$7\r\nchannel\r\n:1\r\n  (订阅确认)
 * *3\r\n$7\r\nmessage\r\n$7\r\nchannel\r\n$5\r\nhello\r\n  (消息推送)
 */
public class PubSubManager {

    /** channel名 -> 订阅的连接列表 */
    private final Map<String, List<Channel>> channels = new ConcurrentHashMap<>();

    /** 连接 -> 该连接订阅的频道 */
    private final Map<Channel, Set<String>> subscriptions = new ConcurrentHashMap<>();

    /**
     * 订阅频道
     *
     * @return 订阅确认消息列表
     */
    public List<RespMessage> subscribe(Channel channel, String... channelNames) {
        Set<String> subs = subscriptions.computeIfAbsent(channel, k -> ConcurrentHashMap.newKeySet());
        List<RespMessage> responses = new ArrayList<>();

        for (String name : channelNames) {
            channels.computeIfAbsent(name, k -> new CopyOnWriteArrayList<>()).add(channel);
            subs.add(name);

            // 返回订阅确认: ["subscribe", channel, numSubscriptions]
            responses.add(new RespArray(
                    new RespBulkString("subscribe"),
                    new RespBulkString(name),
                    new RespInteger(subs.size())
            ));
        }
        return responses;
    }

    /**
     * 取消订阅
     */
    public List<RespMessage> unsubscribe(Channel channel, String... channelNames) {
        Set<String> subs = subscriptions.get(channel);
        if (subs == null) subs = Collections.emptySet();

        List<RespMessage> responses = new ArrayList<>();
        String[] names = channelNames.length == 0 ? subs.toArray(new String[0]) : channelNames;

        for (String name : names) {
            List<Channel> list = channels.get(name);
            if (list != null) {
                list.remove(channel);
                if (list.isEmpty()) channels.remove(name);
            }
            subs.remove(name);

            responses.add(new RespArray(
                    new RespBulkString("unsubscribe"),
                    new RespBulkString(name),
                    new RespInteger(subs.size())
            ));
        }
        if (channelNames.length > 0 && subs.isEmpty()) {
            subscriptions.remove(channel);
        }
        return responses;
    }

    /**
     * 发布消息到频道
     *
     * @return 收到消息的订阅者数量
     */
    public int publish(String channel, String message) {
        List<Channel> subscribers = channels.get(channel);
        if (subscribers == null || subscribers.isEmpty()) return 0;

        RespArray msg = new RespArray(
                new RespBulkString("message"),
                new RespBulkString(channel),
                new RespBulkString(message)
        );

        int count = 0;
        for (Channel ch : subscribers) {
            if (ch.isActive()) {
                ch.writeAndFlush(msg);
                count++;
            }
        }
        return count;
    }

    /**
     * 连接断开时清理
     */
    public void onChannelInactive(Channel channel) {
        Set<String> subs = subscriptions.remove(channel);
        if (subs != null) {
            for (String name : subs) {
                List<Channel> list = channels.get(name);
                if (list != null) {
                    list.remove(channel);
                    if (list.isEmpty()) channels.remove(name);
                }
            }
        }
    }

    /**
     * 判断连接是否处于订阅模式
     */
    public boolean isSubscribed(Channel channel) {
        return subscriptions.containsKey(channel) && !subscriptions.get(channel).isEmpty();
    }

    /**
     * 获取连接订阅的频道数
     */
    public int subscriptionCount(Channel channel) {
        Set<String> subs = subscriptions.get(channel);
        return subs == null ? 0 : subs.size();
    }
}
