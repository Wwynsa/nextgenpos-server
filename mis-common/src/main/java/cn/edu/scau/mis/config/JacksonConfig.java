package cn.edu.scau.mis.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

    /**
     * Jackson 默认会把 JSON 小数 1.5 截断成整数 1；数量字段必须严格拒绝这类输入。
     */
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer strictIntegerDeserialization() {
        return builder -> builder.featuresToDisable(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
    }
}
