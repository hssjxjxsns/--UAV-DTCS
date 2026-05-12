package com.csu.cityuavdtcs;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SpringBootApplication
@MapperScan("com.csu.cityuavdtcs.mapper")
@EnableScheduling
public class CityUavDtcsApplication {

    private static final Logger logger = LoggerFactory.getLogger(CityUavDtcsApplication.class);

    @Value("${amap.key:}")
    private String amapKey;

    public static void main(String[] args) {
        SpringApplication.run(CityUavDtcsApplication.class, args);
    }

}
