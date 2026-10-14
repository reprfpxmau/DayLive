package com.aidiary.config;

import com.aidiary.common.utils.JsonUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String,Object> redisTemplate(RedisConnectionFactory factory){
        RedisTemplate<String,Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);

        // Key用String，hash的key也是String
        StringRedisSerializer stringSer = StringRedisSerializer.UTF_8;
        template.setKeySerializer(stringSer);
        template.setHashKeySerializer(stringSer);

        // Value 用JsonUtils的同一个ObjectMapper，保证序列化规则与HTTP接口一致
        RedisSerializer<Object> jsonSer = new JacksonJsonRedisSerializer<>(
                JsonUtils.MAPPER, Object.class);
        template.setValueSerializer(jsonSer);
        template.setHashValueSerializer(jsonSer);

        template.afterPropertiesSet();
        return template;
    }
}
