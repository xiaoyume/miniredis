package com.miniredis.replication.master;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 主从复制管理器。
 *
 * Redis复制机制详解：
 *
 * 全量同步(Full Resync)流程：
 * 1. Slave发送PSYNC命令（带runid和offset）
 * 2. Master返回 +FULLRESYNC runid offset
 * 3. Master执行BGSAVE生成RDB文件
 * 4. Master将RDB发送给Slave
 * 5. 同时，Master将RDB生成期间的新命令写入replication backlog
 * 6. Slave加载RDB，然后从backlog获取增量数据
 *
 * 增量同步(Partial Resync)流程：
 * 1. Slave断线重连，发送PSYNC runid offset
 * 2. Master检查offset是否在backlog范围内
 * 3. 如果在，返回 +CONTINUE，发送backlog中offset之后的数据
 * 4. 如果不在，降级为全量同步
 *
 * Replication Backlog：
 * - 一个固定大小的环形缓冲区（默认1MB）
 * - 存储最近的写命令
 * - 用于增量同步和命令传播
 *
 * 为什么Redis复制是异步的？
 * 1. 性能：同步复制会阻塞Master等待Slave确认，严重影响吞吐量
 * 2. 可用性：如果Slave宕机，Master不应该被阻塞
 * 3. 代价：异步复制可能丢数据（Master宕机时，未传播到Slave的命令）
 * 4. 权衡：Redis选择了性能和可用性，牺牲了少量一致性
 *
 * 本模块为骨架实现，展示架构设计。
 */
public class ReplicationManager {

    private static final Logger log = LoggerFactory.getLogger(ReplicationManager.class);

    private final String runId;
    private long replicationOffset;

    /** 复制积压缓冲区大小 */
    private static final int BACKLOG_SIZE = 1024 * 1024; // 1MB

    /** 环形缓冲区 */
    private final byte[] backlog = new byte[BACKLOG_SIZE];
    private int backlogOffset;

    public ReplicationManager() {
        this.runId = generateRunId();
        this.replicationOffset = 0;
        this.backlogOffset = 0;
    }

    /**
     * 写命令传播到backlog
     */
    public void propagateToBacklog(byte[] data) {
        for (byte b : data) {
            backlog[backlogOffset % BACKLOG_SIZE] = b;
            backlogOffset++;
        }
        replicationOffset += data.length;
    }

    /**
     * 检查是否可以增量同步
     */
    public boolean canPartialResync(long slaveOffset) {
        long gap = replicationOffset - slaveOffset;
        return gap >= 0 && gap <= BACKLOG_SIZE;
    }

    /**
     * 获取backlog中指定offset之后的数据
     */
    public byte[] getBacklogData(long fromOffset, int length) {
        byte[] data = new byte[length];
        int start = (int) (fromOffset % BACKLOG_SIZE);
        for (int i = 0; i < length; i++) {
            data[i] = backlog[(start + i) % BACKLOG_SIZE];
        }
        return data;
    }

    public String getRunId() { return runId; }
    public long getReplicationOffset() { return replicationOffset; }

    private String generateRunId() {
        return String.format("%040x", System.nanoTime());
    }
}
