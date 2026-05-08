# MiniRedis

一个用 Java 17 + Netty 从零实现的 Redis 兼容缓存服务器。

## 项目特点

- **完整 RESP 协议**: 兼容 `redis-cli` 直接连接
- **五大核心数据结构**: String, Hash, List, Set, ZSet
- **Redis 底层思想**: SDS、渐进式Rehash、QuickList、跳表
- **过期机制**: 惰性删除 + 定时删除
- **持久化**: RDB 快照 + AOF 日志
- **事务**: MULTI/EXEC/DISCARD/WATCH（乐观锁）
- **Pub/Sub**: 发布订阅模式
- **主从复制**: 全量同步 + 增量同步（骨架）
- **分层架构**: 协议层、命令层、存储层、持久化层分离

## 快速开始

### 环境要求

- Java 17+
- Maven 3.8+

### 编译

```bash
cd miniredis
mvn clean package -DskipTests
```

### 启动

```bash
java -jar miniredis-server/target/miniredis-server-1.0.0-SNAPSHOT.jar
```

默认监听端口 6379。

### 测试

```bash
# 使用 redis-cli 连接
redis-cli -p 6379

# 基础操作
redis> PING
PONG

redis> SET name mini
OK

redis> GET name
"mini"

redis> DEL name
(integer) 1

redis> KEYS *
(empty array)

# Hash
redis> HSET user name alice age 30
(integer) 2

redis> HGET user name
"alice"

redis> HGETALL user
1) "name"
2) "alice"
3) "age"
4) "30"

# List
redis> LPUSH list a b c
(integer) 3

redis> LRANGE list 0 -1
1) "c"
2) "b"
3) "a"

# Set
redis> SADD tags java redis
(integer) 2

redis> SMEMBERS tags
1) "java"
2) "redis"

# ZSet
redis> ZADD scores 100 alice 90 bob
(integer) 2

redis> ZRANGE scores 0 -1
1) "bob"
2) "alice"

# 过期
redis> SET session abc
OK

redis> EXPIRE session 10
(integer) 1

redis> TTL session
(integer) 10

# Pub/Sub
redis> SUBSCRIBE channel
1) "subscribe"
2) "channel"
3) (integer) 1

# 另一个终端
redis> PUBLISH channel hello
(integer) 1
```

## 项目结构

```
miniredis/
├── pom.xml                          # 父POM
├── miniredis-protocol/              # RESP协议编解码
│   └── src/main/java/.../protocol/
│       ├── model/                   # RespMessage, RespArray, RespBulkString...
│       ├── decoder/                 # RespDecoderHandler
│       └── encoder/                 # RespEncoderHandler
├── miniredis-core/                  # 核心工具类
│   └── src/main/java/.../core/
│       ├── config/                  # ServerConfig
│       ├── exception/               # MiniRedisException, CommandException
│       └── util/                    # 通用工具
├── miniredis-storage/               # 数据存储引擎
│   └── src/main/java/.../storage/
│       ├── data/                    # SDS, SkipList, QuickList, RedisHash...
│       ├── expire/                  # ExpireManager（惰性+定时删除）
│       ├── command/                 # Command接口 + CommandRegistry
│       │   └── impl/               # 所有命令实现（GET/SET/HSET/LPUSH...）
│       └── engine/                  # Database（键空间）
├── miniredis-server/                # Netty TCP服务器
│   └── src/main/java/.../server/
│       ├── netty/                   # MiniRedisServer, ChannelInitializer
│       ├── handler/                 # CommandHandler, ConnectionContext
│       ├── pubsub/                  # PubSubManager
│       └── transaction/             # TransactionContext
├── miniredis-persistence/           # 持久化
│   └── src/main/java/.../persistence/
│       ├── rdb/                     # RDB快照
│       └── aof/                     # AOF日志
├── miniredis-replication/           # 主从复制
│   └── src/main/java/.../replication/
│       └── master/                  # ReplicationManager
├── miniredis-client/                # Java客户端
└── docs/                            # 文档
```

## 已实现的命令

### String
GET, SET, APPEND, STRLEN, INCR, DECR, INCRBY, MGET, MSET

### Hash
HSET, HGET, HDEL, HEXISTS, HGETALL, HKEYS, HVALS, HLEN, HMSET, HMGET, HINCRBY

### List
LPUSH, RPUSH, LPOP, RPOP, LLEN, LRANGE, LINDEX

### Set
SADD, SREM, SISMEMBER, SMEMBERS, SCARD, SPOP

### ZSet
ZADD, ZREM, ZSCORE, ZRANK, ZRANGE, ZCARD

### Key
DEL, EXISTS, KEYS, TYPE, RENAME, EXPIRE, EXPIREAT, TTL, PERSIST

### Server
PING, ECHO, DBSIZE, FLUSHDB, SELECT, INFO

### Pub/Sub
SUBSCRIBE, UNSUBSCRIBE, PUBLISH

### Transaction
MULTI, EXEC, DISCARD, WATCH

## 核心设计文档

- [架构设计](docs/ARCHITECTURE.md) - 整体架构、模块依赖、核心流程

## 与 Redis 官方实现对比

| 特性 | Redis | MiniRedis |
|------|-------|-----------|
| 语言 | C | Java 17 |
| 网络模型 | 单线程事件循环 | Netty多线程Reactor |
| 内存分配 | jemalloc | JVM GC |
| String编码 | int/embstr/raw SDS | Java String/SDS |
| Hash编码 | ziplist/hashtable | LinkedHashMap+渐进Rehash |
| List编码 | quicklist | QuickList(链表+ArrayList) |
| ZSet编码 | ziplist/skiplist | SkipList+HashMap |
| 持久化 | fork+COW | 后台线程 |
| 复制 | 异步+PSYNC | 骨架实现 |

## 运行测试

```bash
mvn test
```

## License

MIT
