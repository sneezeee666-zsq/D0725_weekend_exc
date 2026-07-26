package com.nuist.exc.controller;

import com.nuist.exc.entity.Order;
import com.nuist.exc.entity.User;
import com.nuist.exc.service.UserService;
import com.nuist.exc.vo.PageResult;
import com.nuist.exc.vo.Result;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    //引入 服务
    private final UserService userService;

    @GetMapping("/{id}")
    public Result<User> getUserById(@PathVariable Long id) {
        return userService.getUserById(id);
    }
    //分页查询用户列表
    //引入pageHelper
    @GetMapping
    public Result<PageResult<User>> selectAll(@RequestParam(defaultValue = "1") Integer pageNum,
                                              @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(PageResult.from(userService.selectAll(pageNum, pageSize)));
    }
    //新增用户
    //tmd没看清要求还有@Valid注释

    //白写了一个动态插入方法
    //我是傻逼
    @PostMapping("/add")
    public Result<User> addUser(@RequestBody User user) {
        return Result.success(userService.addUser(user));
    }
    //现在写@Valid版本

    //mapper就不动了，当我是傻逼吧
    //正常查全部就行了
    @PostMapping
    public Result<User> addUser2(@Valid @RequestBody User user) {
        return Result.success(userService.addUser(user));
    }

    //更新用户，请求体参数JSON
    //返回值User
    @PutMapping("/{id}")
    public Result<User> updateUser(@PathVariable Long id, @RequestBody User user) {
        return Result.success(userService.updateUser(id, user));
    }

    @DeleteMapping("/{id}")
    public Result<Long> deleteUser(@PathVariable Long id) {
        return Result.success(userService.deleteUser(id));
    }

    //4.2.1 一对一关联：用户 → 用户详情
    @GetMapping("/{id}/profile")
    public Result<User> getUserProfile(@PathVariable Long id) {
        return Result.success(userService.getUserByIdWithProfile(id));
    }

//    4.2.2 一对多关联：用户 → 订单列表
    @GetMapping("/{id}/orders")
    public Result<User> getUserWithOrders(@PathVariable Long id){
        return Result.success(userService.getUserByIdWithOrders(id));
    }

    //其他注解的新增断点（4.5.1 ）
    //暂时不知道有什么软用
    //GET	/api/users/ua
    //读取请求头中的 User-Agent	@RequestHeader("User-Agent")
    //先都不写service，仅仅是先写着
    @GetMapping("/ua")
    public Result<String> getUserAgent(@RequestHeader("User-Agent") String userAgent) {
        return Result.success(userAgent);
    }
    //GET	/api/users/session-info
    // 读取 Cookie 中的 JSESSIONID	@CookieValue("JSESSIONID")
    @GetMapping("/session-info")
    public Result<String> getSessionInfo(@CookieValue("JSESSIONID") String sessionId) {
        return Result.success(sessionId);
    }
    //GET	/api/users/search	按条件搜索用户	@ModelAttribute 绑定查询条件对象
    @GetMapping("/search")
    public Result<PageResult<User>> search(@ModelAttribute User user){
        return Result.success(PageResult.from(userService.selectAll(1,10)));
    }
    //POST	/api/login	用户登录，创建 HttpSession	HttpSession 对象注入
    //（真实登录已移至 AuthController，此处只是注解练习占位）
    @PostMapping("/login")
    public Result<String> login(HttpSession session){
        return Result.error(400,"请通过 POST /api/login 进行登录，喵！");
    }
}





















