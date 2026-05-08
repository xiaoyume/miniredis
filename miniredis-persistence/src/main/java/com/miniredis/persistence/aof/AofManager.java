package com.miniredis.persistence.aof;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.channels.FileChannel;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * AOF (Append Only File) 持久化管理器。
 *
 * AOF记录所有写命令，以RESP格式追加到文件末尾。
 * 服务器重启时，通过重放AOF文件恢复数据。
 *
 * fsync策略详解：
 * - no: 由OS决定何时fsync，性能最好但可能丢数据
 * - everysec: 每秒fsync一次（推荐），最多丢1秒数据
 * - always: 每次写入都fsync，最安全但性能最差
 *
 * 为什么Redis可能丢数据？
 * 1. AOF everysec策略：如果服务器宕机，最后1秒的数据可能未fsync到磁盘
 * 2. 主从复制是异步的：Master写入成功即返回，Slave可能还没收到
 * 3. 网络分区：Sentinel故障转移期间可能丢失数据
 *
 * AOF重写原理：
 * - AOF文件会不断增长（同一个key被多次SET，每次都记录）
 * - 重写(rewrite)：读取当前数据状态，生成新的AOF文件（只包含最新值）
 * - 重写在后台进行（fork子进程），不影响主进程
 * - 重写期间的新命令同时写入旧AOF和重写缓冲区
 * - 重写完成后，将缓冲区追加到新AOF，然后替换旧文件
 */
public class AofManager {

    private static final Logger log = LoggerFactory.getLogger(AofManager.class);

    private final String filename;
    private final String fsyncPolicy; // no, everysec, always

    private BufferedWriter writer;
    private final BlockingQueue<String> writeQueue = new LinkedBlockingQueue<>();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private Thread writerThread;
    private Thread fsyncThread;

    public AofManager(String filename, String fsyncPolicy) {
        this.filename = filename;
        this.fsyncPolicy = fsyncPolicy;
    }

    /**
     * 启动AOF
     */
    public void start() throws IOException {
        writer = new BufferedWriter(new FileWriter(filename, true));
        running.set(true);

        // 写入线程
        writerThread = new Thread(this::writeLoop, "aof-writer");
        writerThread.setDaemon(true);
        writerThread.start();

        // everysec策略：每秒fsync一次
        if ("everysec".equals(fsyncPolicy)) {
            fsyncThread = new Thread(this::fsyncLoop, "aof-fsync");
            fsyncThread.setDaemon(true);
            fsyncThread.start();
        }

        log.info("AOF started with fsync policy: {}", fsyncPolicy);
    }

    /**
     * 追加命令到AOF（RESP格式）
     */
    public void append(String respCommand) {
        writeQueue.offer(respCommand);
    }

    /**
     * 关闭AOF
     */
    public void shutdown() {
        running.set(false);
        try {
            if (writer != null) writer.close();
        } catch (IOException e) {
            log.error("Error closing AOF writer", e);
        }
        if (writerThread != null) writerThread.interrupt();
        if (fsyncThread != null) fsyncThread.interrupt();
    }

    private void writeLoop() {
        while (running.get()) {
            try {
                String cmd = writeQueue.take();
                writer.write(cmd);
                writer.newLine();

                if ("always".equals(fsyncPolicy)) {
                    writer.flush();
                    // 在真实系统中应该调用 FileChannel.force(true)
                }
            } catch (InterruptedException e) {
                break;
            } catch (IOException e) {
                log.error("AOF write error", e);
            }
        }
    }

    private void fsyncLoop() {
        while (running.get()) {
            try {
                Thread.sleep(1000);
                writer.flush();
            } catch (InterruptedException e) {
                break;
            } catch (IOException e) {
                log.error("AOF fsync error", e);
            }
        }
    }
}
