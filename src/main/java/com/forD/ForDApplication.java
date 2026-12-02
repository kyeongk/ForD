package com.forD;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.forD.mapper")
@EnableScheduling
public class ForDApplication extends SpringBootServletInitializer {

	public static void main(String[] args) {
		SpringApplication.run(ForDApplication.class, args);
	}

	//외부 톰캣에 war로 배포할 때 사용
	@Override
	protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
		return application.sources(ForDApplication.class);
	}
}
