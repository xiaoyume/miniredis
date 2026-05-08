# MiniRedis 架构设计

## 一、总体架构图

```
┌─────────────────────────────────────────────────────────────────┐
│                        MiniRedis Server                         │
│                                                                 │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │                    Network Layer (Netty)                   │  │
│  │  ┌─────────────┐  ┌──────────────┐  ┌─────────────────┐  │  │
│  │  │ Boss Group   │  │ Worker Group  │  │ Channel Pipeline│  │  │
│  │  │ (Accept)     │─>│ (IO Read/Write│─>│ Decoder→Handler │  │  │
│  │  │              │  │              │  │ →Encoder        │  │  │
│  │  └─────────────┘  └──────────────┘  └─────────────────┘  │  │
│  └───────────────────────────────────────────────────────────┘  │
│                              │                                  │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │                   Protocol Layer (RESP)                    │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐    │  │
│  │  │ RespDecoder   │  │ RespEncoder   │  │ RespMessage   │    │  │
│  │  │ (ByteBuf→Msg) │  │ (Msg→ByteBuf) │  │ (Model)      │    │  │
│  │  └──────────────┘  └──────────────┘  └──────────────┘    │  │
│  └───────────────────────────────────────────────────────────┘  │
│                              │                                  │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │                   Command Layer                            │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐    │  │
│  │  │CommandRegistry│  │CommandHandler │  │ Command Impl  │    │  │
│  │  │ (注册中心)    │  │ (分发器)     │  │ (GET/SET/...) │    │  │
│  │  └──────────────┘  └──────────────┘  └──────────────┘    │  │
│  └───────────────────────────────────────────────────────────┘  │
│                              │                                  │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │                   Storage Layer                            │  │
│  │  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐    │  │
│  │  │ Database  │ │ SDS      │ │SkipList  │ │QuickList │    │  │
│  │  │ (键空间)  │ │(动态字符串)│ │ (跳表)   │ │(快表)    │    │  │
│  │  └──────────┘ └──────────┘ └──────────┘ └──────────┘    │  │
│  │  ┌──────────┐ ┌──────────┐ ┌──────────┐                 │  │
│  │  │RedisHash │ │ RedisSet │ │RedisZSet │                 │  │
│  │  │(渐进Rehash)│ │ (集合)  │ │(有序集合)│                 │  │
│  │  └──────────┘ └──────────┘ └──────────┘                 │  │
│  └───────────────────────────────────────────────────────────┘  │
│                              │                                  │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │                 Persistence Layer                          │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐    │  │
│  │  │ RDB Snapshot  │  │ AOF Log      │  │ ExpireManager │    │  │
│  │  │ (二进制快照)  │  │ (追加日志)   │  │ (过期管理)    │    │  │
│  │  └──────────────┘  └──────────────┘  └──────────────┘    │  │
│  └───────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
```

## 二、模块依赖关系

```
miniredis-server ──> miniredis-protocol
                 ──> miniredis-storage ──> miniredis-core
                 ──> miniredis-persistence ──> miniredis-storage
                 ──> miniredis-replication ──> miniredis-protocol
                                           ──> miniredis-storage
```

## 三、核心请求处理流程

```
redis-cli                          MiniRedis Server
   │                                      │
   │──── TCP Connect ────────────────────>│ (Boss Group: Accept)
   │                                      │ (Register to Worker Group)
   │                                      │
   │──── *3\r\n$3\r\nSET\r\n... ────────>│ RespDecoderHandler (解码)
   │                                      │       │
   │                                      │       ▼
   │                                      │ CommandHandler (命令分发)
   │                                      │       │
   │                                      │       ▼
   │                                      │ SetCommand.execute()
   │                                      │       │
   │                                      │       ▼
   │                                      │ Database.put(key, value)
   │                                      │       │
   │                                      │       ▼
   │                                      │ RespEncoderHandler (编码)
   │                                      │       │
   │<──── +OK\r\n ───────────────────────│<──────┘
```

## 四、核心类图

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│ RespMessage  │<────│RespSimpleStr│     │  RespError   │
│  +type       │     │  +content   │     │  +content    │
│  +encode()   │     └─────────────┘     └─────────────┘
└──────┬──────┘     ┌─────────────┐     ┌─────────────┐
       ├───────────>│RespBulkString│     │  RespArray   │
       │            │  +content    │     │  +elements   │
       │            │  +isNull     │     │  +toArgs()   │
       │            └─────────────┘     └─────────────┘
       │            ┌─────────────┐
       └───────────>│ RespInteger  │
                    │  +value      │
                    └─────────────┘

┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   Command    │────>│ CommandReg  │     │   Database   │
│  +name()     │     │  +register()│     │  +put()      │
│  +execute()  │     │  +get()     │     │  +get()      │
└──────┬──────┘     └─────────────┘     │  +delete()   │
       │                                 │  +keys()     │
  ┌────┴────┐   ┌──────────┐           └──────┬──────┘
  │GetCommand│   │SetCommand│                  │
  │DelCommand│   │HSetCmd   │           ┌──────┴──────┐
  │KeysCmd   │   │LPushCmd  │           │ RedisObject  │
  │PingCmd   │   │ZAddCmd   │           │  +type       │
  │ ...      │   │ ...      │           │  +data       │
  └──────────┘   └──────────┘           └─────────────┘
```

## 五、Netty Pipeline 设计

```
Inbound:  TCP ByteBuf → RespDecoderHandler → CommandHandler
Outbound: RespEncoderHandler ← TCP ByteBuf
```

每个Handler职责：
- **RespDecoderHandler**: 将字节流解码为RespMessage（处理TCP粘包/拆包）
- **CommandHandler**: 解析命令名、参数，分发到对应Command执行
- **RespEncoderHandler**: 将RespMessage编码为字节流发送给客户端

## 六、数据结构设计

| Redis类型 | 底层实现 | 核心思想 | 时间复杂度 |
|-----------|---------|---------|-----------|
| String | SDS (Simple Dynamic String) | 预分配+惰性释放 | O(1) |
| Hash | HashMap + 渐进式Rehash | 分摊扩容成本 | O(1)均摊 |
| List | QuickList (链表+数组) | 减少指针开销 | O(1)头尾 |
| Set | HashSet | dict实现 | O(1) |
| ZSet | SkipList + HashMap | 多层索引+快速查找 | O(logN) |

## 七、线程模型

```
┌─────────────────────────────────────────────────┐
│                  MiniRedis Server                │
│                                                  │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐      │
│  │ Boss-1   │  │ Worker-1 │  │ Worker-2 │ ...  │
│  │ (Accept) │  │ (IO+Cmd) │  │ (IO+Cmd) │      │
│  └──────────┘  └──────────┘  └──────────┘      │
│                                                  │
│  ┌──────────────────────────────────────────┐   │
│  │         ScheduledExecutorService          │   │
│  │         (定时删除过期Key)                  │   │
│  └──────────────────────────────────────────┘   │
└─────────────────────────────────────────────────┘
```
