package com.miniredis.core.exception;

/**
 * MiniRedis运行时异常基类。
 * 所有业务异常继承此类，便于统一错误处理。
 */
public class MiniRedisException extends RuntimeException {

    public MiniRedisException(String message) {
        super(message);
    }

    public MiniRedisException(String message, Throwable cause) {
        super(message, cause);
    }
}
