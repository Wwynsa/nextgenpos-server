package cn.edu.scau.mis;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("cn.edu.scau.mis.mapper") // 让启动类跨模块扫描到 pos 模块里的 mapper 接口
public class MisServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(MisServerApplication.class, args);
    }
}