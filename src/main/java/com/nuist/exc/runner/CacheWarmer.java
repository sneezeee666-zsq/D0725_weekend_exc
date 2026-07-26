package com.nuist.exc.runner;

import com.nuist.exc.entity.User;
import com.nuist.exc.mapper.UserMapper;
import com.nuist.exc.util.RedisUtil;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CacheWarmer implements ApplicationRunner {
    private static final Logger logger = LoggerFactory.getLogger(CacheWarmer.class);
    private final UserMapper userMapper;
    private final RedisUtil redisUtil;
    @Value("${app.redis.key-prefix}")
    private String redisPrefix;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        // 1. 查询所有用户
        List<User> userList = userMapper.selectAll();
        // 2. 遍历写入 Redis（demo:user:{id}）
        for (User user : userList) {
            String key = redisPrefix + "user:" + user.getId();
            redisUtil.set(key, user, 1800);
            logger.info("缓存预热：{} -> {}", key, user.getName());
        }
        logger.info("缓存预热完成，共加载 {} 个用户", userList.size());
    }
}
