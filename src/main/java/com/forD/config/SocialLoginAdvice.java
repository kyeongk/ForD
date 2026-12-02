package com.forD.config;

import java.util.List;

import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

//모든 화면에서 ${socialProviders} 로 켜져 있는 소셜 로그인 제공자를 알 수 있게 한다
@ControllerAdvice
public class SocialLoginAdvice {
	private final List<String> providers;

	public SocialLoginAdvice(Environment env) {
		this.providers=SocialLoginConfig.enabledProviders(env);
	}

	@ModelAttribute("socialProviders")
	public List<String> socialProviders() {
		return providers;
	}
}
