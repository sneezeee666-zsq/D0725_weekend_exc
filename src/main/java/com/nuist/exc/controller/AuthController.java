package com.nuist.exc.controller;

import com.nuist.exc.entity.User;
import com.nuist.exc.service.UserService;
import com.nuist.exc.vo.Result;
import jakarta.servlet.http.HttpSession;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    /**
     * 用户登录
     */
    @PostMapping("/api/login")
    public Result<User> login(@RequestBody LoginRequest req, HttpSession session) {
        Result<User> result = userService.login(req.getUsername(), req.getPassword());
        if (result.getCode() == 200) {
            // 作业要求：session 中存入 userId（Long 类型），与拦截器检查的 key 一致
            session.setAttribute("userId", result.getData().getId());
        }
        return result;
    }

    /**
     * 获取当前登录用户信息
     */
    @GetMapping("/api/users/me")
    public Result<User> currentUser(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return Result.error(401, "请先登录");
        }
        // 从数据库重新查询最新信息
        return userService.getUserById(userId);
    }

    /**
     * 退出登录
     */
    @GetMapping("/api/logout")
    public Result<Void> logout(HttpSession session) {
        session.removeAttribute("userId");
        return Result.success("退出成功，喵！", null);
    }

    // ========== DTO ==========

    @Data
    public static class LoginRequest {
        private String username;
        private String password;
    }
}
