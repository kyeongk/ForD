package com.forD.config;

import java.util.List;

import com.forD.mail.MailService;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import lombok.AllArgsConstructor;

//설정에 따라 켜지고 꺼지는 기능을 모든 화면에서 알 수 있게 한다
//  ${socialProviders} : 켜져 있는 소셜 로그인 제공자 (google, kakao)
//  ${mailEnabled}     : 메일 발송(이메일 인증, 비밀번호 찾기)을 쓸 수 있는지
@ControllerAdvice
@AllArgsConstructor
public class SocialLoginAdvice {
	private SocialProviders providers;
	private MailService mailService;

	@ModelAttribute("socialProviders")
	public List<String> socialProviders() {
		return providers.getEnabled();
	}

	@ModelAttribute("mailEnabled")
	public boolean mailEnabled() {
		return mailService.isEnabled();
	}
}
