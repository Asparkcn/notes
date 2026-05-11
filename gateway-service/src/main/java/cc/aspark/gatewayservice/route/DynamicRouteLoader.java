package cc.aspark.gatewayservice.route;

import cc.aspark.gatewayservice.properties.RouteProperties;
import cn.hutool.json.JSONUtil;
import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.config.listener.Listener;
import com.alibaba.nacos.api.exception.NacosException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionWriter;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import javax.annotation.PostConstruct;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;

@Slf4j
@Component
@RequiredArgsConstructor
public class DynamicRouteLoader {

    private final NacosConfigManager nacosConfigManager;
    private final RouteDefinitionWriter routeDefinitionWriter;

    private final RouteProperties routeProperties;
    private final Set<String> routeIds = new HashSet<>();


    @PostConstruct
    public void initRouteConfigListener() throws NacosException, JsonProcessingException {
        ConfigService configService = nacosConfigManager.getConfigService();
        String configYaml = configService
                .getConfigAndSignListener(routeProperties.getDataId(),
                        routeProperties.getGroup(),
                        5000,
                        new Listener() {
            @Override
            public Executor getExecutor() {
                return null;
            }

            @Override
            public void receiveConfigInfo(String configYaml) {
                try {
                    refreshConfig(configYaml);
                } catch (JsonProcessingException e) {
                    throw new RuntimeException(e);
                }
            }
        });
        refreshConfig(configYaml);
    }

    private void refreshConfig(String configYaml) throws JsonProcessingException {
        log.info("监听到路由配置变更\n{}", configYaml);
        // Yaml 转 Json String
        ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());
        ObjectMapper jsonMapper = new ObjectMapper();
        Object configObject = yamlMapper.readValue(configYaml, Object.class);
        String configJsonStr = jsonMapper.writeValueAsString(configObject);

        List<RouteDefinition> routeDefinitions = JSONUtil.toList(configJsonStr, RouteDefinition.class);

        routeIds.forEach(routeId -> routeDefinitionWriter.delete(Mono.just(routeId)).subscribe());

        routeIds.clear();

        routeDefinitions.forEach(routeDefinition -> {
            routeDefinitionWriter.save(Mono.just(routeDefinition)).subscribe();
            routeIds.add(routeDefinition.getId());
        });
    }
}
