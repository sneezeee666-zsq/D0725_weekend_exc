package com.nuist.exc.entity;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class User {
    private Long id;

    @NotBlank(message = "用户名不能为空,喵呜！")
    private String name;

    @Min(value = 0, message = "年龄不能小于0,喵呜！")
    @Max(value = 150, message = "年龄不能超过150,喵呜！")
    private Integer age;

    @Email(message = "邮箱格式不正确,喵呜！")
    private String email;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    private UserProfile userProfile;
    //关联的订单列表
    private List<Order> orders;
}
