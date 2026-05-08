# Redis 核心原理深度解析

## 一、Redis 为什么快？

Redis 单机可达 10w+ QPS，核心原因：

### 1. 纯内存操作
- 所有数据存储在内存中，读写速度是磁盘的 10万倍
- 内存随机访问延迟 ~100ns，磁盘 ~10ms

### 2. 单线程模型（Redis 6.0 之前）
- 避免了线程上下文切换开销（每次 ~1-10μs）
- 避免了锁竞争（无锁设计）
- 单线程不代表只能用一个核：网络IO、持久化等可以用多线程

### 3. IO 多路复用
- 使用 epoll/kqueue 同时监听大量 socket
- 一个线程处理成千上万的连接
- 非阻塞IO，事件驱动

### 4. 高效数据结构
- SDS: O(1) 长度获取，预分配减少内存分配
- 跳表: O(logN) 范围查询，比红黑树实现更简单
- 压缩列表: 连续内存，CPU缓存友好
- 渐进式Rehash: 避免一次性rehash阻塞

### 5. 通信协议简单
- RESP 文本协议，解析简单高效
- Pipeline 批量命令减少网络往返

## 二、IO 多路复用

### 什么是IO多路复用？
- 一个线程同时监控多个文件描述符（socket）
- 当某个fd就绪（可读/可写）时，通知应用程序处理
- 避免了每个连接一个线程的资源浪费

### epoll vs select vs poll

| 特性 | select | poll | epoll |
|------|--------|------|-------|
| 最大连接数 | 1024 | 无限 | 无限 |
| fd检查方式 | 遍历O(N) | 遍历O(N) | 回调O(1) |
| fd拷贝 | 每次全拷贝 | 每次全拷贝 | mmap共享 |
| 触发方式 | 水平触发 | 水平触发 | 边缘触发/水平触发 |

Redis 使用 epoll（Linux）/ kqueue（macOS）：
```
epoll_create()  -> 创建epoll实例
epoll_ctl()     -> 注册/修改/删除fd
epoll_wait()    -> 等待事件（阻塞）
```

### epoll 工作流程
```
1. 创建 epoll 实例
2. 将所有客户端 socket 注册到 epoll
3. 调用 epoll_wait() 等待事件
4. 当有 socket 可读时，epoll_wait 返回就绪列表
5. 依次处理每个就绪的 socket（读取命令、执行、返回结果）
6. 回到步骤 3
```

## 三、Reactor 模式

Redis 和 Netty 都使用 Reactor 模式处理网络事件。

### 单 Reactor 单线程（Redis 6.0 之前）
```
┌─────────────────────────────────────────┐
│              Reactor (单线程)            │
│                                         │
│   ┌───────────┐    ┌───────────────┐   │
│   │ epoll_wait │───>│ 事件分发器     │   │
│   └───────────┘    └───────┬───────┘   │
│                            │            │
│              ┌─────────────┼────────┐   │
│              ▼             ▼        ▼   │
│        ┌─────────┐  ┌─────────┐ ┌──┐  │
│        │Accept   │  │ Read/   │ │..│  │
│        │Handler  │  │ Write   │ │  │  │
│        └─────────┘  └─────────┘ └──┘  │
└─────────────────────────────────────────┘
```

### 主从 Reactor（Netty 模型，MiniRedis 使用）
```
┌──────────────────────────────────────────────────┐
│  Boss EventLoopGroup (1线程)                      │
│  └── 负责 Accept 事件，将新连接注册到 Worker       │
│                                                  │
│  Worker EventLoopGroup (N线程，N=CPU核数)          │
│  ├── Worker-1: 管理连接1, 连接2, ... 的IO读写     │
│  ├── Worker-2: 管理连接3, 连接4, ... 的IO读写     │
│  └── Worker-N: ...                               │
│                                                  │
│  每个Worker内部:                                  │
│  ┌─────────────────────────────────────┐         │
│  │  epoll_wait ──> 事件 ──> Handler链  │         │
│  └─────────────────────────────────────┘         │
└──────────────────────────────────────────────────┘
```

Redis 6.0+ 多线程IO模型：
```
主线程 ──> 接收连接
       ──> 将socket分配给IO线程
       ──> IO线程读取命令（多线程并行）
       ──> 主线程执行命令（单线程，保证原子性）
       ──> IO线程写回结果（多线程并行）
```

## 四、跳表（Skip List）原理

### 为什么Redis选择跳表？

1. **范围查询**：跳表 O(logN + M)，红黑树 O(N)
2. **实现简单**：跳表代码量远少于红黑树旋转操作
3. **并发友好**：跳表加锁粒度更细
4. **内存局部性**：跳表节点在内存中更连续

### 跳表结构
```
Level 3: HEAD ────────────────────────────> 50 ─────────> NIL
Level 2: HEAD ──────────────> 30 ─────────> 50 ─────────> NIL
Level 1: HEAD ──> 10 ──────> 30 ──> 40 ──> 50 ──> 60 ──> NIL
```

### 查找过程（查找 40）
```
Level 3: HEAD -> 50 (50 > 40, 下降)
Level 2: HEAD -> 30 (30 < 40, 继续) -> 50 (50 > 40, 下降)
Level 1: HEAD -> 10 -> 30 -> 40 (找到!)
```

### 时间复杂度分析
- 每层期望节点数：N * p (p=0.25)
- 期望层数：log(1/p)(N) = log4(N)
- 查找：每层最多比较 1/p = 4 次
- 总比较次数：4 * log4(N) = O(logN)

### 空间复杂度
- 期望指针数：N/(1-p) = N/0.75 ≈ 1.33N
- 比红黑树（2N指针）更省空间

## 五、渐进式 Rehash

### 问题
当哈希表负载因子过高时，需要扩容（rehash）。
但一次性迁移所有 bucket 会阻塞 Redis 数秒。

### 解决方案：渐进式 Rehash
```
初始状态:
ht[0] = [A, B, C, D]  (size=4, used=4)
ht[1] = null
rehashidx = -1

开始 rehash:
ht[0] = [A, B, C, D]  (size=4)
ht[1] = [_, _, _, _, _, _, _, _]  (size=8)
rehashidx = 0

每处理一个命令，迁移 ht[0][rehashidx]:
Step 1: ht[0][0] 的 A 迁移到 ht[1]
Step 2: ht[0][1] 的 B 迁移到 ht[1]
...
Step 4: ht[0] 清空，释放 ht[0]，ht[1] 变成 ht[0]
```

### 负载因子
```
负载因子 = used / size

扩容条件:
- 没有 BGSAVE: load_factor >= 1
- 有 BGSAVE: load_factor >= 5 (避免 fork 时 rehash)

缩容条件:
- load_factor < 0.1
```

### 查询/插入期间的 rehash
```
查询 key:
1. 先查 ht[0]
2. 如果正在 rehash，也查 ht[1]

插入新 key:
1. 只插入 ht[1]（新表）
2. 这样保证 ht[0] 只减不增，最终清空
```

## 六、AOF 重写

### 问题
AOF 文件会不断增长。同一个 key 被 SET 100 次，AOF 记录 100 条命令。

### 解决方案：AOF 重写
读取当前数据状态，生成新的 AOF 文件（只包含最新值）。

```
旧 AOF:
SET name "a"
SET name "b"
SET name "c"
HSET user age 20
HSET user age 30

重写后:
SET name "c"
HSET user age 30
```

### 重写流程
```
1. 主进程 fork() 子进程
2. 子进程遍历数据库，生成新 AOF 文件
3. 同时，主进程的新命令写入：
   - 旧 AOF 文件（正常追加）
   - AOF 重写缓冲区
4. 子进程完成，通知主进程
5. 主进程将重写缓冲区的内容追加到新 AOF
6. 原子替换旧 AOF 文件
```

### fork() 和 Copy-On-Write
```
fork() 创建子进程，共享父进程的内存空间
- 初始状态：父子进程共享同一份物理内存（只读）
- 当父进程修改某个 page 时：
  - 操作系统复制该 page（COW）
  - 父进程修改副本
  - 子进程仍读原 page
```

## 七、过期删除策略

### 为什么 Redis 不实时删除？
如果有 100 万个 key 同时过期，瞬间删除会阻塞 Redis 数秒。

### Redis 的策略：惰性删除 + 定期删除

**惰性删除**（Lazy Expiration）：
- 访问 key 时才检查是否过期
- 优点：CPU 友好
- 缺点：内存不友好，过期 key 可能长期占用内存

**定期删除**（Active Expiration）：
- 每 100ms 随机抽取 20 个带过期时间的 key
- 删除其中过期的 key
- 如果过期比例 > 25%，重复此过程
- 限制单次执行时间（~1ms），避免阻塞

### 为什么用随机采样？
- 遍历所有 key 成本太高
- 随机采样在统计上足够有效
- 过期比例高时多删，低时少删（自适应）

## 八、主从复制

### 全量同步 (Full Resync)
```
Slave                    Master
  │                        │
  │── PSYNC ? -1 ────────>│
  │                        │
  │<── +FULLRESYNC runid ──│
  │         offset          │
  │                        │
  │     (Master BGSAVE)    │
  │                        │
  │<──── RDB file ─────────│
  │                        │
  │     (加载RDB)          │
  │                        │
  │<──── backlog data ─────│ (增量部分)
```

### 增量同步 (Partial Resync)
```
Slave (断线重连)          Master
  │                        │
  │── PSYNC runid offset ─>│
  │                        │
  │   (检查offset是否在    │
  │    backlog范围内)       │
  │                        │
  │<── +CONTINUE ──────────│
  │                        │
  │<──── backlog delta ────│ (只发送差量)
```

### 为什么是异步的？
1. 同步复制会阻塞 Master 等待 Slave 确认
2. Slave 宕机不应影响 Master
3. 权衡：选择性能和可用性，牺牲少量一致性

## 九、Pipeline

### 问题
每个命令都需要一次网络往返（RTT）。
N 个命令需要 N 次 RTT，网络延迟成为瓶颈。

### 解决方案：Pipeline
将多个命令打包发送，减少 RTT。

```
没有 Pipeline:
Client ──> SET k1 v1 ──> Server
Client <── OK ────────── Server (1 RTT)
Client ──> SET k2 v2 ──> Server
Client <── OK ────────── Server (1 RTT)
Client ──> GET k1 ─────> Server
Client <── v1 ────────── Server (1 RTT)
Total: 3 RTT

有 Pipeline:
Client ──> SET k1 v1 ──> Server
           SET k2 v2
           GET k1
Client <── OK ────────── Server
           OK
           v1
Total: 1 RTT
```

### 实现原理
```
1. 客户端将多个命令缓冲到本地
2. 一次性发送所有命令
3. 服务端依次执行，将结果缓冲
4. 一次性返回所有结果
```

## 十、Redis 事务

### MULTI/EXEC 流程
```
MULTI           -> OK
SET k1 v1       -> QUEUED
SET k2 v2       -> QUEUED
EXEC            -> [OK, OK]
```

### 为什么不是"真"事务？

1. **没有回滚**：命令执行失败不会回滚已执行的命令
```redis
MULTI
SET k1 v1       -> QUEUED
INCR k1         -> QUEUED  (k1是字符串，INCR会失败)
SET k2 v2       -> QUEUED
EXEC
-> OK           (k1设置成功)
-> ERR          (INCR失败)
-> OK           (k2设置成功，不会回滚)
```

2. **没有隔离级别**：单线程模型保证命令串行执行
3. **WATCH 是乐观锁**：只在 EXEC 时检查

### WATCH 机制（CAS）
```
WATCH k1        -> 记录 k1 的版本号
MULTI
SET k1 v2       -> QUEUED
EXEC            -> 检查 k1 版本号是否变化
                   如果变了，返回 nil（事务失败）
```

## 十一、Lua 脚本原理

Redis 支持在服务器端执行 Lua 脚本：

```redis
EVAL "return redis.call('SET', KEYS[1], ARGV[1])" 1 mykey myvalue
```

### 为什么用 Lua？
1. **原子性**：Lua 脚本在 Redis 中原子执行（单线程保证）
2. **减少网络往返**：复杂逻辑只需一次 EVAL
3. **条件执行**：实现 CAS 操作（WATCH 的替代方案）

### 执行流程
```
1. 客户端发送 EVAL 命令
2. Redis 加载 Lua 脚本到 Lua 环境
3. 执行脚本，通过 redis.call() 调用 Redis 命令
4. 脚本期间阻塞其他所有命令（原子性保证）
5. 返回脚本执行结果
```

### 注意事项
- Lua 脚本不应执行时间过长（阻塞其他客户端）
- Redis 5.0+ 引入 Redis Functions 替代 Lua
- 脚本会被缓存（通过 SHA1 摘要）

## 十二、内存淘汰策略

当内存达到 maxmemory 时，Redis 的淘汰策略：

| 策略 | 说明 |
|------|------|
| noeviction | 不淘汰，写操作返回错误 |
| allkeys-lru | 所有key中淘汰最近最少使用的 |
| volatile-lru | 有过期时间的key中淘汰LRU |
| allkeys-lfu | 所有key中淘汰最不常用的 |
| volatile-lfu | 有过期时间的key中淘汰LFU |
| allkeys-random | 所有key中随机淘汰 |
| volatile-random | 有过期时间的key中随机淘汰 |
| volatile-ttl | 淘汰TTL最小的key |

### LRU 近似算法
Redis 不使用真正的 LRU（需要维护链表），而是使用近似算法：
1. 随机采样 N 个 key
2. 从中淘汰访问时间最早的
3. N 越大，越接近真正的 LRU

### LFU (Least Frequently Used)
- 每个 key 维护一个访问计数器（8位，最大255）
- 使用对数递增：访问次数越多，增长越慢
- 加入时间衰减：长时间不访问，计数器递减
