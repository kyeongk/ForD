package com.forD.config;

import java.util.List;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

//켜져 있는 소셜 로그인 제공자 목록(google, kakao). 키가 설정된 것만 들어 있다
@Component
public class SocialProviders {
	private final List<String> enabled;

	public SocialProviders(Environment env) {
		this.enabled=SocialLoginConfig.enabledProviders(env);
	}

	public List<String> getEnabled() {
		return enabled;
	}
	public boolean isEnabled(String provider) {
		return enabled.contains(provider);
	}
}
