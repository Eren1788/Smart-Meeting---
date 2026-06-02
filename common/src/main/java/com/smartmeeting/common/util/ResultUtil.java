package com.smartmeeting.common.util;

import com.smartmeeting.common.dto.Result;

/**
 * 统一返回结果工具类
 */
public class ResultUtil {

    public static <T> Result<T> success(T data) {
        return Result.success(data);
    }

    public static <T> Result<T> success() {
        return Result.success();
    }

    public static <T> Result<T> error(String message) {
        return Result.error(message);
    }

    public static <T> Result<T> error(int code, String message) {
        return Result.error(code, message);
    }

    public static <T> Result<T> unauthorized() {
        return Result.unauthorized();
    }

    public static <T> Result<T> forbidden() {
        return Result.forbidden();
    }
}
