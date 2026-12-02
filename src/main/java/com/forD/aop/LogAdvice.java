package com.forD.aop;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

import lombok.extern.log4j.Log4j2;

@Aspect
@Log4j2
@Component
public class LogAdvice {
	@Before("execution(* com.forD.service.AdminBoardService*.*(..))")
	public void logBefore() {
		log.info("------");
	}

}
