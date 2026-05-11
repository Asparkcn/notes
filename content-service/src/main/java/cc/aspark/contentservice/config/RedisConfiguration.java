package cc.aspark.contentservice.config;

import cc.aspark.contentservice.properties.RedissonSentinelProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.RequiredArgsConstructor;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.codec.JsonJacksonCodec;
import org.redisson.config.Config;
import org.redisson.config.ReadMode;
import org.redisson.config.SentinelServersConfig;
import org.redisson.config.SubscriptionMode;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.nio.charset.StandardCharsets;

@Configuration
@RequiredArgsConstructor
public class RedisConfiguration {

    private final RedissonSentinelProperties sentinelProperties;

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory redisConnectionFactory) {
        RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();
        redisTemplate.setConnectionFactory(redisConnectionFactory);
        redisTemplate.setKeySerializer(new StringRedisSerializer(StandardCharsets.UTF_8));
        redisTemplate.setValueSerializer(new StringRedisSerializer(StandardCharsets.UTF_8));
        redisTemplate.afterPropertiesSet();
        return redisTemplate;
    }

    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory redisConnectionFactory) {
        StringRedisTemplate stringRedisTemplate = new StringRedisTemplate();
        stringRedisTemplate.setConnectionFactory(redisConnectionFactory);
        stringRedisTemplate.setKeySerializer(new StringRedisSerializer(StandardCharsets.UTF_8));
        stringRedisTemplate.setValueSerializer(new StringRedisSerializer(StandardCharsets.UTF_8));
        return stringRedisTemplate;
    }

    @Bean
    public RedissonClient redissonClient() {
        Config config = new Config();

        SentinelServersConfig sentinelServersConfig = config.useSentinelServers()
                .setMasterName(sentinelProperties.getMasterName())
                .setPassword(sentinelProperties.getPassword())
                .setMasterConnectionMinimumIdleSize(sentinelProperties.getMasterConnectionMinimumIdleSize())
                .setMasterConnectionPoolSize(sentinelProperties.getMasterConnectionPoolSize())
                .setSlaveConnectionMinimumIdleSize(sentinelProperties.getSlaveConnectionMinimumIdleSize())
                .setSlaveConnectionPoolSize(sentinelProperties.getSlaveConnectionPoolSize())
                .setIdleConnectionTimeout(sentinelProperties.getIdleConnectionTimeout())
                .setConnectTimeout(sentinelProperties.getConnectTimeout())
                .setTimeout(sentinelProperties.getTimeout())
                .setRetryAttempts(sentinelProperties.getRetryAttempts())
                .setRetryInterval(sentinelProperties.getRetryInterval())
                .setReadMode(ReadMode.valueOf(sentinelProperties.getReadMode()))
                .setSubscriptionMode(SubscriptionMode.valueOf(sentinelProperties.getSubscriptionMode()));

        // 添加哨兵节点
        for (String sentinel : sentinelProperties.getSentinels()) {
            sentinelServersConfig.addSentinelAddress("redis://" + sentinel);
        }

        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        config.setCodec(new JsonJacksonCodec(objectMapper));
        return Redisson.create(config);
    }
}
