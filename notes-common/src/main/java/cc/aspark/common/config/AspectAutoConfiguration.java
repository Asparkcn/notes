package cc.aspark.common.config;

import cc.aspark.common.aspect.NeedLoginAspect;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AspectAutoConfiguration {

    @Bean
    public NeedLoginAspect needLoginAspect() {
        return new NeedLoginAspect();
    }

}
