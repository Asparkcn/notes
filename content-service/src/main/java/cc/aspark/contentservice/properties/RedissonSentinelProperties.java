package cc.aspark.contentservice.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "redisson.sentinel")
public class RedissonSentinelProperties {
    private String masterName;
    private List<String> sentinels;
    private String password;
    private int masterConnectionMinimumIdleSize = 32;
    private int masterConnectionPoolSize = 64;
    private int slaveConnectionMinimumIdleSize = 32;
    private int slaveConnectionPoolSize = 64;
    private int idleConnectionTimeout = 10000;
    private int connectTimeout = 10000;
    private int timeout = 3000;
    private int retryAttempts = 3;
    private int retryInterval = 1500;
    private String readMode = "SLAVE";
    private String subscriptionMode = "MASTER";
}