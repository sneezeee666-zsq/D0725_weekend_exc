package com.nuist.exc.vo;

import lombok.Data;

//封装类，快速获取并且进行统一json格式返回
@Data
public class Result<T> {
    private Integer code;   //json状态码
    private String message;  //json信息
    private T data;          //json数据

    //封装一些静态方法 方便用户快速设置和获得result对象
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("操作成功，喵！");
        result.setData(data);
        return result;
    }
    //重载一下，传消息
    public static <T> Result<T> success(String message,T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage(message);
        result.setData(data);
        return result;
    }
    //什么都不传，无参
    public static <T> Result<T> success() {
        return success(null);
    }
    //错误的状态码
    public static <T> Result<T> error(String message) {
        return error(500,message);
    }
    public static <T> Result<T> error(Integer code,String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        return result;
    }
}


