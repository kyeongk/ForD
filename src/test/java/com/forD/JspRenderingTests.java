package com.forD;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import com.forD.security.social.PendingSocialLink;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import jakarta.servlet.http.HttpSession;

//실제 내장 톰캣으로 JSP 를 끝까지 렌더링해 본다(MockMvc 는 JSP 를 실행하지 않아서 문법 오류를 잡지 못한다).
//DB 가 없어도 열리는 화면만 다룬다.
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
		"ford.oauth.google.client-id=test-google-id",
		"ford.oauth.google.client-secret=test-google-secret",
		"ford.oauth.kakao.client-id=test-kakao-id",
		"ford.oauth.kakao.client-secret=test-kakao-secret" })
@Import(JspRenderingTests.PendingLinkSetup.class)
class JspRenderingTests {

	//테스트 전용: "비밀번호 확인을 기다리는 연결"이 있는 세션을 만들어 준다.
	//실제로는 제공자에 다녀와야 생기는 상태라서 테스트에서 직접 넣는다. (/resources/** 는 로그인 없이 열리는 경로)
	@TestConfiguration
	static class PendingLinkSetup {
		@Bean
		PendingLinkController pendingLinkController() {
			return new PendingLinkController();
		}
	}

	@Controller
	static class PendingLinkController {
		@GetMapping("/resources/test-only/pending-link")
		String pending(HttpSession session) {
			session.setAttribute("ford.social.pendingLink", PendingSocialLink.of("google", "111", "drama01", "길동", "me@gmail.com"));
			return "redirect:/social/link";
		}
	}

	@Value("${local.server.port}")
	private int port;

	private final HttpClient client = HttpClient.newBuilder()
			.cookieHandler(new CookieManager())
			.followRedirects(HttpClient.Redirect.NORMAL)
			.build();

	private HttpResponse<String> get(String path) throws Exception {
		return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build(),
				HttpResponse.BodyHandlers.ofString());
	}

	@Test
	void loginPageRendersWithSocialButtons() throws Exception {
		HttpResponse<String> response = get("/customLogin");

		assertEquals(200, response.statusCode());
		assertTrue(response.body().contains("/oauth2/authorization/google"));
		assertTrue(response.body().contains("카카오로 계속하기"));
		assertTrue(response.body().contains("name=\"_csrf\""));
	}

	@Test
	void signUpPageRendersWithSocialButtons() throws Exception {
		HttpResponse<String> response = get("/member/signUp");

		assertEquals(200, response.statusCode());
		assertTrue(response.body().contains("/oauth2/authorization/kakao"));
		assertTrue(response.body().contains("Google로 계속하기"));
	}

	@Test
	void linkConfirmationPageRendersForAWaitingLink() throws Exception {
		HttpResponse<String> response = get("/resources/test-only/pending-link");

		assertEquals(200, response.statusCode());
		assertTrue(response.uri().getPath().endsWith("/social/link"));
		assertTrue(response.body().contains("계정 연결"));
		assertTrue(response.body().contains("Google 계정의 이메일로 이미 가입된 계정이 있습니다."));
		//아이디는 앞 두 글자만 보인다
		assertTrue(response.body().contains("dr*****"));
		assertFalse(response.body().contains("drama01"));
		assertTrue(response.body().contains("action=\"/social/link\""));
	}

	@Test
	void linkConfirmationPageWithoutAWaitingLinkGoesToLogin() throws Exception {
		HttpResponse<String> response = get("/social/link");

		assertEquals(200, response.statusCode());
		assertTrue(response.uri().getPath().endsWith("/customLogin"));
	}
}
