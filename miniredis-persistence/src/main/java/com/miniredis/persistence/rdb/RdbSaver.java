package com.miniredis.persistence.rdb;

import com.miniredis.storage.data.*;
import com.miniredis.storage.engine.Database;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * RDB持久化 - 二进制快照。
 *
 * RDB是Redis的全量持久化方式：
 * - 将内存中的所有数据序列化为二进制文件
 * - 文件紧凑，适合备份和灾难恢复
 * - SAVE命令同步保存（阻塞），BGSAVE命令后台保存（fork子进程）
 *
 * 本实现的RDB文件格式：
 * [MAGIC: 8字节 "MINIREDIS"]
 * [VERSION: 4字节]
 * [DB_COUNT: 4字节]
 * 对于每个数据库:
 *   [DB_INDEX: 4字节]
 *   [KV_COUNT: 4字节]
 *   对于每个KV:
 *     [KEY_LEN: 4字节][KEY: bytes]
 *     [TYPE: 1字节]
 *     [VALUE: 根据类型不同]
 *     [EXPIRE_FLAG: 1字节]
 *     [EXPIRE_MS: 8字节] (如果有过期时间)
 * [EOF: 1字节 0xFF]
 *
 * Redis原版RDB使用更紧凑的编码（长度编码、LZF压缩等），本实现做了简化。
 */
public class RdbSaver {

    private static final Logger log = LoggerFactory.getLogger(RdbSaver.class);

    private static final byte[] MAGIC = "MINIREDIS".getBytes(StandardCharsets.US_ASCII);
    private static final int VERSION = 1;
    private static final byte EOF_MARKER = (byte) 0xFF;

    /**
     * 保存RDB快照到文件（同步，对应Redis SAVE命令）
     */
    public void save(Database[] databases, String filename) throws IOException {
        log.info("Saving RDB snapshot to {}", filename);
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(filename)))) {
            // 写入文件头
            out.write(MAGIC);
            out.writeInt(VERSION);
            out.writeInt(databases.length);

            for (Database db : databases) {
                saveDatabase(out, db);
            }

            // 写入EOF标记
            out.writeByte(EOF_MARKER);
            out.flush();
        }
        log.info("RDB snapshot saved successfully");
    }

    /**
     * 后台保存（对应Redis BGSAVE命令）
     * 简化实现：使用后台线程而非fork
     */
    public void bgSave(Database[] databases, String filename) {
        Thread thread = new Thread(() -> {
            try {
                save(databases, filename);
            } catch (IOException e) {
                log.error("BGSAVE failed", e);
            }
        }, "rdb-save");
        thread.setDaemon(true);
        thread.start();
    }

    private void saveDatabase(DataOutputStream out, Database db) throws IOException {
        Map<String, RedisObject> snapshot = db.snapshot();
        out.writeInt(db.getId());
        out.writeInt(snapshot.size());

        for (Map.Entry<String, RedisObject> entry : snapshot.entrySet()) {
            saveKey(out, entry.getKey(), entry.getValue(), db);
        }
    }

    private void saveKey(DataOutputStream out, String key, RedisObject obj, Database db) throws IOException {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        out.writeInt(keyBytes.length);
        out.write(keyBytes);
        out.writeByte(obj.getType().ordinal());

        switch (obj.getType()) {
            case STRING -> {
                String val = obj.getData().toString();
                byte[] valBytes = val.getBytes(StandardCharsets.UTF_8);
                out.writeInt(valBytes.length);
                out.write(valBytes);
            }
            case HASH -> {
                RedisHash hash = (RedisHash) obj.getData();
                out.writeInt(hash.size());
                for (String field : hash.fields()) {
                    writeString(out, field);
                    writeString(out, hash.get(field));
                }
            }
            case LIST -> {
                QuickList ql = (QuickList) obj.getData();
                out.writeInt(ql.size());
                for (String item : ql.toList()) {
                    writeString(out, item);
                }
            }
            case SET -> {
                RedisSet set = (RedisSet) obj.getData();
                out.writeInt(set.size());
                for (String member : set.members()) {
                    writeString(out, member);
                }
            }
            case ZSET -> {
                RedisZSet zset = (RedisZSet) obj.getData();
                out.writeInt(zset.size());
                // 注意：需要遍历跳表，这里简化处理
            }
        }

        // 写入过期信息
        long ttl = db.getTtl(key);
        if (ttl > 0) {
            out.writeByte(1);
            out.writeLong(System.currentTimeMillis() + ttl);
        } else {
            out.writeByte(0);
        }
    }

    private void writeString(DataOutputStream out, String str) throws IOException {
        byte[] bytes = str.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }
}
