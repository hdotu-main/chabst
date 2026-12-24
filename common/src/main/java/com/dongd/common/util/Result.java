package com.dongd.common.util;

import lombok.Data;

@Data
public class Result<T> {

    private String code;
    private String message;
    private T data;

    public static <T> Result<T> success() {
        Result<T> result = new Result<>();
        result.code = "200";
        result.message = "success";
        return result;
    }

    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.code = "200";
        result.data = data;
        result.message = "success";
        return result;
    }

    public static <T> Result<T> success(T data, String message) {
        Result<T> result = new Result<>();
        result.code = "200";
        result.data = data;
        result.message = message;
        return result;
    }

    public static <T> Result<T> error() {
        Result<T> result = new Result<>();
        result.code = "500";
        result.message = "error";
        return result;
    }

    public static <T> Result<T> error(String message) {
        Result<T> result = new Result<>();
        result.code = "500";
        result.message = message;
        return result;
    }

    public static <T> Result<T> error(String message, T data) {
        Result<T> result = new Result<>();
        result.code = "500";
        result.message = message;
        result.data = data;
        return result;
    }
}
