package com.example.demo.common;

public class ApiResult<T> {

    private int code;
    private String message;
    private T data;

    public static <T> ApiResult<T> ok(T data) {
        return of(0, "ok", data);
    }

    public static <T> ApiResult<T> ok(String message, T data) {
        return of(0, message, data);
    }

    public static <T> ApiResult<T> fail(int code, String message) {
        return of(code, message, null);
    }

    private static <T> ApiResult<T> of(int code, String message, T data) {
        ApiResult<T> r = new ApiResult<>();
        r.code = code;
        r.message = message;
        r.data = data;
        return r;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }
}
