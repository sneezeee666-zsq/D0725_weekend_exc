package com.nuist.exc.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.nuist.exc.entity.User;
import com.nuist.exc.mapper.UserMapper;
import com.nuist.exc.service.UserService;
import com.nuist.exc.util.RedisUtil;
import com.nuist.exc.vo.Result;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserMapper userMapper;
    private final RedisUtil redisUtil;
    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);

    @Value("${app.redis.key-prefix}")
    private String redisPrefix;

    @Override
    public Result<User> getUserById(Long id) {
        String key = redisPrefix + "user:" + id;
        try {
            if (redisUtil.hasKey(key)) {
                Object cached = redisUtil.get(key);
                if (cached instanceof User) {
                    return Result.success("缓存命中！喵喵喵！", (User) cached);
                }
                // 缓存类型不匹配（比如之前存了 Hash），删掉它，走数据库
                redisUtil.delete(key);
            }
        } catch (Exception e) {
            // Redis 异常不阻塞主流程，降级到数据库
            logger.warn("Redis 缓存读取异常，降级到数据库：{}", e.getMessage());
        }
        // 缓存未命中或异常：从数据库查
        User user = userMapper.getUserById(id);
        if (user == null) {
            return Result.error("不存在大人您要查的数据，喵呜！");
        }
        // 写入缓存（String 类型，整个对象序列化）
        redisUtil.set(key, user, 600);
        return Result.success("缓存未命中，已写入Redis", user);
    }


    @Override
    public PageInfo<User> selectAll(Integer pageNum, Integer pageSize) {
        //1.设置分页参数，这一行代码之后的查询会自动实现分页
        //作业 6.1：分页查询以 demo:user:page:{pageNum}:{pageSize} 为 Key 缓存（TTL 5 分钟）
        String pageKey = redisPrefix + "user:page:" + pageNum + ":" + pageSize;
        Object cachedPage = redisUtil.get(pageKey);
        if (cachedPage instanceof PageInfo) {
            @SuppressWarnings("unchecked")
            PageInfo<User> pageInfo = (PageInfo<User>) cachedPage;
            logger.info("分页缓存命中：{}", pageKey);
            return pageInfo;
        }
        PageHelper.startPage(pageNum, pageSize);
        //2.执行查询（该查询的select结尾会自动添加LIMIT）
        List<User> userList = userMapper.selectAll();
        //3.获取分页结果（PageInfo包装分页结果）
        PageInfo<User> pageInfo = new PageInfo<>(userList);
        //写入分页缓存，TTL 5 分钟
        redisUtil.set(pageKey, pageInfo, 300);
        return pageInfo;
    }

    @Override
    public User addUser(User user) {
        userMapper.addUser(user);
        //作业 6.1：新增用户后删除所有分页缓存
        redisUtil.deleteByPattern(redisPrefix + "user:page:*");
        return user;
    }

    @Override
    public User updateUser(Long id, User user) {
        userMapper.updateUser(id, user);
        //作业 6.1：更新用户后删除单用户缓存 + 所有分页缓存
        redisUtil.delete(redisPrefix + "user:" + id);
        redisUtil.deleteByPattern(redisPrefix + "user:page:*");
        return user;
    }

    @Override
    public Long deleteUser(Long id) {
        userMapper.deleteUser(id);
        //作业 6.1：删除用户后删除单用户缓存 + 所有分页缓存
        redisUtil.delete(redisPrefix + "user:" + id);
        redisUtil.deleteByPattern(redisPrefix + "user:page:*");
        return id;
    }

    @Override
    public User getUserByIdWithProfile(Long id) {
        //作业 6.2：用户详情缓存 key 为 demo:user:profile:{id}
        String key = redisPrefix + "user:profile:" + id;
        Object cached = redisUtil.get(key);
        if (cached instanceof User) {
            return (User) cached;
        }
        User user = userMapper.getUserByIdWithProfile(id);
        if (user != null) {
            redisUtil.set(key, user, 600);
        }
        return user;
    }

    @Override
    public User getUserByIdWithOrders(Long id) {
        //作业 6.2：用户订单列表缓存 key 为 demo:user:orders:{id}
        String key = redisPrefix + "user:orders:" + id;
        Object cached = redisUtil.get(key);
        if (cached instanceof User) {
            return (User) cached;
        }
        User user = userMapper.getUserByIdWithOrders(id);
        if (user != null) {
            redisUtil.set(key, user, 600);
        }
        return user;
    }

    @Override
    public Result<User> login(String username, String password) {
        // 1. 按用户名查找用户
        User user = userMapper.selectByName(username);
        // 2. 校验用户是否存在且密码正确（demo 简化：密码固定为 "123456"）
        if (user == null || !"123456".equals(password)) {
            return Result.error(401, "用户名或密码错误");
        }
        return Result.success(user);
    }

}
