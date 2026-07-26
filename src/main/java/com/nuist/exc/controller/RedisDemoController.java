package com.nuist.redis.controller;

import com.nuist.redis.util.RedisUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/redis/demo")
@RequiredArgsConstructor
public class RedisDemoController {
    private final RedisUtil redisUtil;
    @Value("${app.redis.key-prefix}")
    private String redisPrefix;
    //String类型测试
    @PostMapping("/string")
    public String stringSet(){
        //模拟从数据库查询到的json
        String userJson= """
                {
                    "id":1001,
                    "name":"Snz",
                    "age":18
                }
                """;
        //将该json缓存到redis种 并且设置10分钟自动过期
        redisUtil.set(redisPrefix+"user:1001",userJson,600);
        return "用户1001已经缓存到redis，喵！10分钟后过期，喵呜！！";
    }
    /*
    * 缓存获取
    * 先查redis 如果redis有就返回（缓存命中）
    * 查redis 没有 就查询mysql（缓存未命中） 在查询完之后将mysql查询结果写入到redis
    *
    * */
    @GetMapping("/string")
    public Object stringGet(){
        //从redis中获取数据
        Object userJson=redisUtil.get(redisPrefix+"user:1001");
        if(userJson==null){
            return "缓存未命中，正在查询数据库...";
        }else {
            //缓存命中
            return "缓存命中！"+userJson;
        }
    }
    /*
    * 计数器：
    * 为什么计数功能需要用redis而不是mysql？
    * mysql的update语句在高并发场景有行级锁（gap lock）的问题，锁竞争导致效率低下
    * redis的incr操作是原子操作，不存在线程安全问题
    *
    * */
    @GetMapping("/string/increment")
    public Object stringIncrement(@RequestParam Long articleId){
        String key = redisPrefix+"article:"+articleId+"views";
        //将对应的点击量自增1
        long increment = redisUtil.incrBy(key, 1);
        return "文章"+articleId+"的点击量+1,当前为："+increment;
    }
    /*Hash类型*/
    //相比于String在json格式里更加好用
    //hash可以实现部分更新
    record UserDTO(String name,Integer age){}
    //record里面自带final修饰只能被赋值1次 自带getter方法
    @PostMapping("/hash")
    public String hashSet(@RequestBody UserDTO userDTO){

        String key = redisPrefix+"user:1002";
        redisUtil.hSet(key,"name",userDTO.name());
        redisUtil.hSet(key,"age",userDTO.age());
        //设置过期时间
        redisUtil.expire(key,600);
        return "用户1002已经缓存到redis，喵！";
    }
    //获取hash的字段（单个/所有）
    @GetMapping("/hash/{userId}/{field}")
    public Object hashGet(@PathVariable String field,@PathVariable Long userId){
        return redisUtil.hGet(redisPrefix+"user:"+userId,field);
    }
    //获取所有字段
    @GetMapping("/hash")
    public Object hashGetAll(){
        return redisUtil.hGetAll(redisPrefix+"user:1002");
    }
    /*
    * list类型测试
    * */
    //模拟最新的动列表，每次有新动态时，最新的在前面 读取的时候读取前n条
    @PostMapping("/list")
    public String listPush(@RequestParam String userId,@RequestParam String message){
        String key = redisPrefix+"timeLine:"+userId;
        redisUtil.lPush(key,message);
        redisUtil.expire(key,1000);
        return "用户"+userId+"的动态已经缓存到redis，喵！";
    }
    //获取最新动态列表 假设10条
    @GetMapping("/list")
    public Object listGet(@RequestParam String userId){
        String key = redisPrefix+"timeLine:"+userId;
        return redisUtil.lRange(key,0,9);
    }

//    set类型测试
    //查询共同好友
    //查询共同好友（交集运算）
    @GetMapping("/mutualFriends")
    public Object mutualFriends(){
        //用户一的好友
        //模拟添加5个
        redisUtil.sAdd(redisPrefix+"user:1001:friends","1002","1008","1009","1005","1006");
        //用户二的好友
        redisUtil.sAdd(redisPrefix+"user:1002:friends","1001","1003","1004","1005","1006");

        Set<Object> mutualFriends = redisUtil.sIntersect(redisPrefix+"user:1001:friends", redisPrefix+"user:1002:friends");
        return mutualFriends;
    }

    //点赞去重
    //set 自带去重 同一个用户的多次点赞会被自动忽略
    //也可以通过s is members 判断某个用户是否已经点赞
    @GetMapping("/like")
    public String like(@RequestParam Long articleId,
                       @RequestParam Long userId){
        String key = redisPrefix+"likes:article:"+articleId;
        // 根据add的返回值来判断用户是否已经点过赞
        long add = redisUtil.sAdd(key, userId);
        return add==1?"点赞文章"+articleId+"成功，喵！":"您已经点过赞了";
    }
    //排行榜显示
    @GetMapping("/zset")
    public Object zSetRank(){
        String key = redisPrefix+"rank:slayTheSpire";
        //初始化玩家分数
        redisUtil.zAdd(key,"Snz",100);
        redisUtil.zAdd(key,"Nyz",90);
        redisUtil.zAdd(key,"Mz",80);
        redisUtil.zAdd(key,"Lz",70);
        redisUtil.zAdd(key,"Kz",60);
        redisUtil.zAdd(key,"Jz",50);
        //按分数获取Top3
        Set<Object> top3 = redisUtil.zReverseRange(key, 0, 2);
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("top3",top3);

        Long rank = redisUtil.zRank(key,"Snz");
        result.put("SnzRank",rank);
        return result;
    }
}






















