package com.forD;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;

//메일 계정을 넣었을 때 화면이 어떻게 달라지는지, 실제 내장 톰캣으로 JSP 를 렌더링해 확인한다.
//(메일을 실제로 보내지는 않는다. DB 가 없어도 열리는 화면만 다룬다)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
		"spring.mail.username=sender@example.com",
		"spring.mail.password=app-password-for-test" })
class MailEnabledTests {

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
	void signUpPageAsksForAnEmailCode() throws Exception {
		HttpResponse<String> response = get("/member/signUp");

		assertEquals(200, response.statusCode());
		assertTrue(response.body().contains("id='emailCodeInput'"));
		assertTrue(response.body().contains("인증번호 받기"));
		assertTrue(response.body().contains("var mailEnabled=true;"));
	}

	@Test
	void loginPageLinksToFindPassword() throws Exception {
		HttpResponse<String> response = get("/customLogin");

		assertEquals(200, response.statusCode());
		assertTrue(response.body().contains("href='/member/findPw'"));
	}

	@Test
	void findPasswordPageRenders() throws Exception {
		HttpResponse<String> response = get("/member/findPw");

		assertEquals(200, response.statusCode());
		assertTrue(response.uri().getPath().endsWith("/member/findPw"));
		assertTrue(response.body().contains("비밀번호 찾기"));
		assertTrue(response.body().contains("id='findPwSendBtn'"));
		//소셜 로그인 키는 넣지 않았으므로 소셜 버튼은 없다
		assertFalse(response.body().contains("/oauth2/authorization/"));
	}
}
