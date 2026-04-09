package cn.intgold.liborder;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("cn.intgold.liborder.mapper")
public class LibOrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibOrderApplication.class, args);
    }
}
