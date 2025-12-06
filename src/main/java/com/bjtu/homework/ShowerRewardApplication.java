package com.bjtu.homework;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.bjtu.homework.dao")
public class ShowerRewardApplication {
    public static void main(String[] args) {
        SpringApplication.run(ShowerRewardApplication.class, args);
    }
}
