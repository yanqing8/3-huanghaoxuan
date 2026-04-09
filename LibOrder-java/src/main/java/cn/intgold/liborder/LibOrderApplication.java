package cn.intgold.liborder;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("cn.intgold.liborder.mapper")
@EnableScheduling
public class LibOrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibOrderApplication.class, args);
    }
}
