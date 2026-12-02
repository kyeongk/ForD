package com.forD.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.oauth2.client.registration.ClientRegistration;

class SocialLoginConfigTests {

	@Test
	void nothingIsEnabledWithoutKeys() {
		MockEnvironment env = new MockEnvironment()
				.withProperty("ford.oauth.google.client-id", "")
				.withProperty("ford.oauth.google.client-secret", "")
				.withProperty("ford.oauth.kakao.client-id", "")
				.withProperty("ford.oauth.kakao.client-secret", "");

		assertTrue(SocialLoginConfig.enabledProviders(env).isEmpty());
	}

	@Test
	void providerNeedsBothIdAndSecret() {
		MockEnvironment env = new MockEnvironment()
				.withProperty("ford.oauth.google.client-id", "google-id")
				.withProperty("ford.oauth.kakao.client-id", "kakao-id")
				.withProperty("ford.oauth.kakao.client-secret", "kakao-secret");

		assertEquals(List.of("kakao"), SocialLoginConfig.enabledProviders(env));
	}

	@Test
	void kakaoRegistrationPointsAtKakaoAndUsesConfiguredScopes() {
		MockEnvironment env = new MockEnvironment()
				.withProperty("ford.oauth.kakao.client-id", "kakao-id")
				.withProperty("ford.oauth.kakao.client-secret", "kakao-secret")
				.withProperty("ford.oauth.kakao.scope", "profile_nickname, account_email");

		ClientRegistration kakao = SocialLoginConfig.registrations(env).get(0);

		assertEquals("https://kauth.kakao.com/oauth/authorize", kakao.getProviderDetails().getAuthorizationUri());
		assertEquals("https://kauth.kakao.com/oauth/token", kakao.getProviderDetails().getTokenUri());
		assertEquals("https://kapi.kakao.com/v2/user/me", kakao.getProviderDetails().getUserInfoEndpoint().getUri());
		assertEquals("id", kakao.getProviderDetails().getUserInfoEndpoint().getUserNameAttributeName());
		assertEquals(Set.of("profile_nickname", "account_email"), kakao.getScopes());
	}

	@Test
	void googleRegistrationAsksForProfileAndEmailOnly() {
		MockEnvironment env = new MockEnvironment()
				.withProperty("ford.oauth.google.client-id", "google-id")
				.withProperty("ford.oauth.google.client-secret", "google-secret");

		ClientRegistration google = SocialLoginConfig.registrations(env).get(0);

		assertEquals("google", google.getRegistrationId());
		assertEquals(Set.of("profile", "email"), google.getScopes());
	}
}
