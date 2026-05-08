package com.miniredis.core.config;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * MiniRedis服务器配置。
 * 包含端口、线程池大小、持久化等核心参数。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServerConfig {

    /** 监听端口 */
    @Builder.Default
    private int port = 6379;

    /** Boss线程数（接收连接） */
    @Builder.Default
    private int bossThreads = 1;

    /** Worker线程数（处理IO） */
    @Builder.Default
    private int workerThreads = Runtime.getRuntime().availableProcessors();

    /** 命令执行线程数 */
    @Builder.Default
    private int commandThreads = Runtime.getRuntime().availableProcessors();

    /** 数据库数量 */
    @Builder.Default
    private int databases = 16;

    /** 默认数据库 */
    @Builder.Default
    private int defaultDatabase = 0;

    /** 最大客户端连接数 */
    @Builder.Default
    private int maxClients = 10000;

    /** RDB文件名 */
    @Builder.Default
    private String rdbFilename = "dump.rdb";

    /** AOF文件名 */
    @Builder.Default
    private String aofFilename = "appendonly.aof";

    /** AOF策略: no, everysec, always */
    @Builder.Default
    private String appendFsync = "everysec";

    /** 是否启用AOF */
    @Builder.Default
    private boolean appendOnly = false;

    /** 工作目录 */
    @Builder.Default
    private String dir = ".";

    /** 日志级别 */
    @Builder.Default
    private String logLevel = "info";
}
