package com.nuist.exc.controller;

import com.nuist.exc.entity.User;
import com.nuist.exc.service.UserService;
import com.nuist.exc.util.RedisUtil;
import com.nuist.exc.vo.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/redis")
@RequiredArgsConstructor
public class RedisDataTypeController {
    private final RedisUtil redisUtil;
    @Value("${app.redis.key-prefix}")
    private String redisPrefix;
    private final UserService userService;
    //String类型测试
    //业务逻辑：缓存用户信息
    @PostMapping("/string")
    public Result<String> stringSet(@RequestBody User user){
        //TODO 这里的user.getId() 获取id的方式，有点问题，如果不写的话，redis里面的key是null
        //但一般情况都不会写
        //评价是：String不适合存储对象，因为对象会变成json
        String key = redisPrefix+"user:"+user.getId();
        //在service层的数据库插入
        userService.addUser(user);
        //再写缓存，加速后续的查询
        //平常业务中 的话 这段插入缓存的代码应该是在service层
        //这里为了和上一个任务 区分开来
        //就写在controller这里了
        redisUtil.set(key,user,600);
        return Result.success("用户"+user.getName()+"已经缓存到redis，喵！10分钟后过期，喵呜！！");
    }
    //Hash：用户对象 Hash 存储，支持部分字段更新
    //POST /api/redis/hash/user（写入）
    // GET /api/redis/hash/user/{id}（全量读取）
    // GET /api/redis/hash/user/{id}/{field}（单字段读取）
    @PostMapping("/hash/user")
    public Result<User> hashSet(@RequestBody User user){
        //和上面一样 存缓存不应该在这写
        //后面不再解释
        //md
        //作业要求：Hash Key 使用 demo:hash:user:{id}，与 String 类型 key demo:user:{id} 区分
        String key = redisPrefix+"hash:user:"+user.getId();
        redisUtil.hSet(key,"name",user.getName());
        redisUtil.hSet(key,"age",user.getAge());
        redisUtil.hSet(key,"email",user.getEmail());
        redisUtil.expire(key,600);
        return Result.success(userService.addUser(user));
    }
    @GetMapping("/hash/user/{id}")
    public Result<User> hashGet(@PathVariable Long id){
        //这里是假设缓存命中的情况
        //作业要求：Hash Key 使用 demo:hash:user:{id}
        String key = redisPrefix+"hash:user:"+id;
        if(redisUtil.hasKey(key)){
            User user = new User();
            user.setName((String) redisUtil.hGet(key,"name"));
            user.setAge((Integer) redisUtil.hGet(key,"age"));
            user.setEmail((String) redisUtil.hGet(key,"email"));
            user.setId(id);
            return Result.success("缓存命中！喵喵喵！",user);
        }else {
            //缓存没命中就从数据库查
            return userService.getUserById(id);
        }
    }
    //单字段读取
    @GetMapping("/hash/user/{id}/{field}")
    public Result<Object> hashGet(@PathVariable Long id,@PathVariable String field){
        //作业要求：Hash Key 使用 demo:hash:user:{id}
        String key = redisPrefix+"hash:user:"+id;
        //分两种情况，缓存命中或者没命中
        if(redisUtil.hasKey(key)){
            return Result.success(redisUtil.hGet(key,field));
        }else{
            //缓存没命中报error
            //前端跳转数据库查询逻辑
            //无法通过字段查询
            return Result.error("缓存未命中，喵呜，请通过数据库直接查询");
        }
    }
    //List：用户对象 List 存储，用户最近动态时间线（最新在前）
    //POST /api/redis/timeline?userId=1&msg=xxx
    // GET /api/redis/timeline?userId=1&count=10
    @PostMapping("/timeline")
    public Result<String> timelineSet(@RequestParam String userId,@RequestParam String msg){
        String key = redisPrefix+"timeLine:"+userId;
        redisUtil.lPush(key,msg);
        redisUtil.expire(key,600);
        return Result.success("用户"+userId+"的动态已经缓存到redis，喵！10分钟后过期，喵呜！！");
    }
    @GetMapping("/timeline")
    public Result<List<Object>> timelineGet(@RequestParam String userId, @RequestParam Integer count){
        String key = redisPrefix+"timeLine:"+userId;
        return Result.success(redisUtil.lRange(key,0,count));
    }
    //Set：用户对象 Set 存储，文章点赞去重 + 共同好友查询（交集）
    //POST /api/redis/like?articleId=1&userId=1
    // GET /api/redis/common-friends?user1=1&user2=2
    @PostMapping("/like")
    public Result<String> likeSet(@RequestParam String articleId,@RequestParam String userId){
        String key = redisPrefix+"like:"+articleId;
        redisUtil.sAdd(key,userId);
        redisUtil.expire(key,600);
        return Result.success("用户"+userId+"给文章"+articleId+"点赞，喵！10分钟后过期，喵呜！！");
    }
    @GetMapping("/common-friends")
    public Result<Set<Object>> commonFriendsGet(@RequestParam String user1, @RequestParam String user2){
        String key1 = redisPrefix+"like:"+user1;
        String key2 = redisPrefix+"like:"+user2;
        return Result.success(redisUtil.sIntersect(key1,key2));
    }
//    ZSet
    //用户积分排行榜
    //POST /api/redis/rank/update?userId=1&score=100
    //GET /api/redis/rank/top?n=10 GET /api/redis/rank/{userId}

    @PostMapping("/rank/update")
    public Result<String> rankUpdate(@RequestParam String userId,@RequestParam Integer score){
        String key = redisPrefix+"rank:";
        redisUtil.zAdd(key,userId,score);
        return Result.success("用户"+userId+"的积分已经更新到redis，喵！10分钟后过期，喵呜！！");
    }
    @GetMapping("/rank/top")
    public Result<Set<Object>> rankTop(@RequestParam Integer n){
        String key = redisPrefix+"rank:";
        return Result.success(redisUtil.zReverseRange(key,0,n));
    }
    //查询某用户排名
    @GetMapping("/rank/{userId}")
    public Result<Long> rankGet(@PathVariable String userId){
        String key = redisPrefix+"rank:";
        Long rank = redisUtil.zRank(key,userId);
        if(rank == null){
            return Result.error("该用户暂无排名，喵呜！");
        }
        return Result.success("用户"+userId+"的排名为第"+(rank+1)+"名",rank+1);
    }

}




















