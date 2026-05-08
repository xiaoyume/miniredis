package com.miniredis.server.transaction;

import com.miniredis.protocol.model.RespMessage;
import com.miniredis.storage.engine.Database;
import com.miniredis.storage.command.Command;

import java.util.*;

/**
 * 事务上下文 - 管理单个连接的事务状态。
 *
 * Redis事务机制：
 * - MULTI: 开启事务，后续命令进入队列而非立即执行
 * - EXEC: 执行队列中的所有命令
 * - DISCARD: 放弃事务，清空队列
 * - WATCH: 监视key，如果key在EXEC前被修改则事务失败（乐观锁/CAS）
 *
 * 为什么Redis事务不是"真事务"？
 * 1. 没有回滚(rollback)：命令执行失败不会回滚已执行的命令
 *    - Redis作者认为：命令失败通常是编程错误，回滚不能修复错误
 *    - 保持简单：回滚实现复杂，性能开销大
 * 2. 没有隔离级别：事务中的命令在EXEC时一次性、顺序执行
 *    - 不存在中间状态被其他客户端看到的问题（单线程模型保证）
 * 3. WATCH是乐观锁：只在EXEC时检查，不是悲观锁
 *
 * WATCH机制（CAS思想）：
 * - WATCH key: 记录key的当前版本（使用修改计数器）
 * - 如果在MULTI/EXEC之间，被WATCH的key被其他客户端修改，EXEC返回nil
 * - 这实现了乐观锁：先修改再检查，失败则重试
 */
public class TransactionContext {

    /** 事务状态 */
    public enum State {
        NONE,       // 非事务状态
        QUEUING     // 命令入队中
    }

    private State state = State.NONE;

    /** 事务队列：存储待执行的命令 */
    private final List<QueuedCommand> queue = new ArrayList<>();

    /** WATCH监视的key -> 创建事务时的修改计数 */
    private final Map<String, Long> watchedKeys = new HashMap<>();

    /** 该连接是否正在等待被WATCH的key的变化 */
    private boolean dirty = false;

    public State getState() { return state; }

    public void multi() {
        state = State.QUEUING;
        queue.clear();
    }

    public void discard() {
        state = State.NONE;
        queue.clear();
        watchedKeys.clear();
        dirty = false;
    }

    /**
     * 将命令加入队列
     */
    public void enqueue(Command command, List<String> args) {
        queue.add(new QueuedCommand(command, args));
    }

    /**
     * 获取队列长度
     */
    public int queueSize() {
        return queue.size();
    }

    public boolean isQueuing() {
        return state == State.QUEUING;
    }

    /**
     * WATCH一个key
     */
    public void watch(String key, long version) {
        watchedKeys.put(key, version);
    }

    /**
     * 标记事务为dirty（被WATCH的key被修改了）
     */
    public void markDirty() {
        if (!watchedKeys.isEmpty()) {
            dirty = true;
        }
    }

    /**
     * 检查WATCH的key是否被修改过
     */
    public boolean isDirty(Map<String, Long> currentVersions) {
        if (dirty) return true;
        for (Map.Entry<String, Long> entry : watchedKeys.entrySet()) {
            Long current = currentVersions.get(entry.getKey());
            if (current != null && !current.equals(entry.getValue())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 执行事务：执行队列中的所有命令
     */
    public List<RespMessage> exec(Database db) {
        state = State.NONE;
        List<RespMessage> results = new ArrayList<>(queue.size());
        for (QueuedCommand qc : queue) {
            results.add(qc.command().execute(db, qc.args()));
        }
        queue.clear();
        watchedKeys.clear();
        dirty = false;
        return results;
    }

    /**
     * 队列中的命令
     */
    public record QueuedCommand(Command command, List<String> args) {}
}
