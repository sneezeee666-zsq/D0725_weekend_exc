package com.nuist.exc.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/*
 * 自定义redisTemplate的序列化方式
 * 默认 JdkSerializationRedisSerializer 会将默认序列化为不可读的二进制格式
 * 需要通过我们手动配置 让所有的redis key 序列化为json
 * */
@Configuration
public class RedisConfig {
    //将该方法返回对象注册为Bean
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        //1.创建RedisTemplate对象
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        //2.设置连接工厂
        template.setConnectionFactory(connectionFactory);
        //3.配置ObjectMapper JackSon的核心配置
        ObjectMapper mapper = new ObjectMapper();
        // 设置可见性 允许所有属性（包括私有属性可以被序列化）
        mapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        //启用默认类型 希望在序列化的时候能够保存完整类路径 方便后续反序列化能够自动识别类型
        mapper.activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL);
        // 注册 JSR310 模块，支持 LocalDateTime 等 Java 8 日期时间类型序列化
        mapper.registerModule(new JavaTimeModule());
        // 将日期序列化为 ISO-8601 字符串，而非时间戳
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        //4.配置json序列化器
        Jackson2JsonRedisSerializer<Object> serializer = new Jackson2JsonRedisSerializer<>(mapper,Object.class);
        //5.设置序列化器
        //配置字符串序列化器 String不做额外处理，保证可读
        StringRedisSerializer stringRedisSerializer = new StringRedisSerializer();
        //6.设置key的序列化方式
        template.setKeySerializer(stringRedisSerializer);
        template.setHashKeySerializer(stringRedisSerializer);
        //7.设置value的序列化方式
        template.setValueSerializer(serializer);
        template.setHashValueSerializer(serializer);
        //8.初始化RedisTemplate（必须调用）
        template.afterPropertiesSet();
        //9.将设置好的redisTemplate对象返回，注册为Spring的Bean
        return template;

    }
}
