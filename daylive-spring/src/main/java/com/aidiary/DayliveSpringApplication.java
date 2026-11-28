package com.aidiary;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * @MapperScan("com.aidiary.**.mapper")
 * 作用：递归扫描指定包及其所有子包
 *  扫描所有mapper
 * */
@SpringBootApplication
@EnableScheduling
@MapperScan("com.aidiary.**.mapper")
public class DayliveSpringApplication {

	public static void main(String[] args) {
		SpringApplication.run(DayliveSpringApplication.class, args);
	}

}
