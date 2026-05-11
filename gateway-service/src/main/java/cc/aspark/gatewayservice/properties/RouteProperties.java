package cc.aspark.gatewayservice.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties("gateway.route")
public class RouteProperties {
    private String dataId;
    private String group;
}
