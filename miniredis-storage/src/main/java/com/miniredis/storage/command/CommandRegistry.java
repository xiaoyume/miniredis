package com.miniredis.storage.command;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 命令注册中心。
 *
 * 负责管理所有Redis命令的注册和查找。
 * 类似Redis的redisCommandTable。
 *
 * 命令查找使用大写的命令名作为key，O(1)时间复杂度。
 * 同时支持命令别名（如SETNX -> SET NX）。
 */
public class CommandRegistry {

    private final Map<String, Command> commands = new HashMap<>();

    /**
     * 注册命令
     */
    public void register(Command command) {
        commands.put(command.name().toUpperCase(), command);
    }

    /**
     * 注册命令别名
     */
    public void registerAlias(String alias, Command command) {
        commands.put(alias.toUpperCase(), command);
    }

    /**
     * 查找命令
     */
    public Command get(String name) {
        return commands.get(name.toUpperCase());
    }

    /**
     * 判断命令是否存在
     */
    public boolean exists(String name) {
        return commands.containsKey(name.toUpperCase());
    }

    /**
     * 获取所有已注册命令名
     */
    public Set<String> getCommandNames() {
        return commands.keySet();
    }

    /**
     * 获取已注册命令数
     */
    public int size() {
        return commands.size();
    }
}
