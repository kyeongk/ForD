package com.forD;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

//소셜 로그인 키를 넣었을 때의 동작 (실제 제공자에 접속하지는 않고, 보내는 주소까지만 확인)
@SpringBootTest(properties = {
		"ford.oauth.google.client-id=test-google-id",
		"ford.oauth.google.client-secret=test-google-secret",
		"ford.oauth.kakao.client-id=test-kakao-id",
		"ford.oauth.kakao.client-secret=test-kakao-secret" })
@AutoConfigureMockMvc
class SocialLoginEnabledTests {

	@Autowired
	private MockMvc mvc;

	@Test
	void googleButtonSendsTheUserToGoogle() throws Exception {
		mvc.perform(get("/oauth2/authorization/google"))
				.andExpect(status().is3xxRedirection())
				.andExpect(header().string("Location", allOf(
						startsWith("https://accounts.google.com/o/oauth2/v2/auth"),
						containsString("client_id=test-google-id"),
						containsString("redirect_uri=http://localhost/login/oauth2/code/google"))));
	}

	@Test
	void kakaoButtonSendsTheUserToKakao() throws Exception {
		mvc.perform(get("/oauth2/authorization/kakao"))
				.andExpect(status().is3xxRedirection())
				.andExpect(header().string("Location", allOf(
						startsWith("https://kauth.kakao.com/oauth/authorize"),
						containsString("client_id=test-kakao-id"),
						containsString("scope=profile_nickname"),
						containsString("redirect_uri=http://localhost/login/oauth2/code/kakao"))));
	}

	@Test
	void loginPageKnowsWhichProvidersAreEnabled() throws Exception {
		mvc.perform(get("/customLogin"))
				.andExpect(status().isOk())
				.andExpect(model().attribute("socialProviders", List.of("google", "kakao")));
	}

	@Test
	void formLoginAndProtectedPagesStillWorkTheSameWay() throws Exception {
		mvc.perform(get("/watched/list")).andExpect(redirectedUrl("/customLogin"));
		mvc.perform(get("/member/signUp")).andExpect(status().isOk());
	}

	@Test
	void failedSocialLoginExplainsWhyOnTheLoginPage() throws Exception {
		mvc.perform(get("/customLogin").param("socialError", "email"))
				.andExpect(model().attribute("error", containsString("이미 같은 이메일")));
		mvc.perform(get("/customLogin").param("socialError", "fail"))
				.andExpect(model().attribute("error", containsString("소셜 로그인에 실패")));
	}
}
