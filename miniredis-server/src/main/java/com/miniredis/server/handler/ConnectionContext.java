package com.miniredis.server.handler;

import com.miniredis.server.transaction.TransactionContext;

/**
 * 每个客户端连接的上下文信息。
 *
 * 包含：
 * - 当前选择的数据库编号（SELECT命令可以切换）
 * - 事务上下文（MULTI/EXEC状态）
 * - 认证状态（预留）
 */
public class ConnectionContext {

    /** 当前数据库编号 */
    private int dbIndex = 0;

    /** 事务上下文 */
    private final TransactionContext transaction = new TransactionContext();

    public int getDbIndex() { return dbIndex; }
    public void setDbIndex(int dbIndex) { this.dbIndex = dbIndex; }
    public TransactionContext transaction() { return transaction; }
}
