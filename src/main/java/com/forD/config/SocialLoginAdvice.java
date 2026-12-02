package com.forD.config;

import java.util.List;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import lombok.AllArgsConstructor;

//모든 화면에서 ${socialProviders} 로 켜져 있는 소셜 로그인 제공자를 알 수 있게 한다
@ControllerAdvice
@AllArgsConstructor
public class SocialLoginAdvice {
	private SocialProviders providers;

	@ModelAttribute("socialProviders")
	public List<String> socialProviders() {
		return providers.getEnabled();
	}
}
