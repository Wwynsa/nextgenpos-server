package cn.edu.scau.mis.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI misOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("NextGenPOS MIS Server API")
                        .description("商品、分类与现金收银接口文档")
                        .version("1.0.0"));
    }
}
