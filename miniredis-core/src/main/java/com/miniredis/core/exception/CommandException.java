package com.miniredis.core.exception;

/**
 * 命令执行异常。
 * 当命令参数错误、类型不匹配等情况时抛出。
 */
public class CommandException extends MiniRedisException {

    private final String errorType;

    public CommandException(String message) {
        super(message);
        this.errorType = "ERR";
    }

    public CommandException(String errorType, String message) {
        super(message);
        this.errorType = errorType;
    }

    public String getErrorType() {
        return errorType;
    }

    public String toRespError() {
        return errorType + " " + getMessage();
    }
}
