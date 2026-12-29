package cn.edu.scau.mis;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
@MapperScan({
        "cn.edu.scau.mis.mapper",
        "cn.edu.scau.mis.sale.infrastructure.persistence.mapper",
        "cn.edu.scau.mis.salereturn.infrastructure.persistence.mapper"
}) // 同时扫描既有商品 Mapper 与销售基础设施 Mapper
public class MisServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(MisServerApplication.class, args);
    }
}
