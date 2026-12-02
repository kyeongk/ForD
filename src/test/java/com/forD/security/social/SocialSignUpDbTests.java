package com.forD.security.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.forD.domain.MemberVO;
import com.forD.mapper.MemberAuthMapper;
import com.forD.mapper.MemberMapper;
import com.forD.security.domain.CustomUser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.transaction.annotation.Transactional;

//실제 MySQL 에 대고 소셜 가입 SQL 을 확인하는 테스트.
//DB 가 있어야 해서 평소 빌드에서는 건너뛰고, 환경변수 FORD_DB_IT=true 를 줬을 때만 돈다.
//(FORD_DB_URL 등 접속 정보도 함께 필요. 테스트가 넣은 데이터는 끝나면 되돌린다)
@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "FORD_DB_IT", matches = "true")
class SocialSignUpDbTests {

	@Autowired
	private MemberMapper memberMapper;
	@Autowired
	private MemberAuthMapper authMapper;
	@Autowired
	private PasswordEncoder passwordEncoder;

	private SocialUserService serviceReturning(Map<String, Object> attributes, String nameKey) {
		return new SocialUserService(
				request -> new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("OAUTH2_USER")), attributes, nameKey),
				memberMapper, authMapper, passwordEncoder);
	}

	private OAuth2UserRequest request(String provider) {
		ClientRegistration registration = ClientRegistration.withRegistrationId(provider)
				.clientId("id").clientSecret("secret")
				.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
				.redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
				.authorizationUri("https://example.com/auth").tokenUri("https://example.com/token")
				.userInfoUri("https://example.com/me").userNameAttributeName("id").build();
		return new OAuth2UserRequest(registration, new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "token",
				Instant.now(), Instant.now().plusSeconds(60)));
	}

	@Test
	void firstLoginSavesTheMemberAndSecondLoginFindsIt() {
		SocialUserService service = serviceReturning(
				Map.of("id", 987654321L, "kakao_account", Map.of("profile", Map.of("nickname", "카카오 길동 😀"))), "id");

		CustomUser first = (CustomUser) service.loadUser(request("kakao"));
		CustomUser second = (CustomUser) service.loadUser(request("kakao"));

		assertEquals("kakao_987654321", first.getUsername());
		assertEquals(first.getUsername(), second.getUsername());
		assertTrue(first.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_USER")));

		MemberVO saved = memberMapper.read("kakao_987654321");
		assertNotNull(saved);
		assertEquals("카카오 길동 😀", saved.getUname());
		assertNull(saved.getUserEmail());
		assertTrue(saved.isSocial());
		assertEquals("kakao", saved.getProvider());
		assertEquals("987654321", saved.getProviderId());
	}

	@Test
	void emailOfAnExistingMemberBlocksSocialSignUp() {
		MemberVO local = new MemberVO();
		local.setUserid("localmember1");
		local.setUserpw(passwordEncoder.encode("passw0rd!"));
		local.setUname("기존회원");
		local.setUserEmail("dup-check@example.com");
		memberMapper.signUp(local);

		SocialUserService service = serviceReturning(
				Map.of("sub", "555", "name", "새 사용자", "email", "dup-check@example.com"), "sub");

		OAuth2AuthenticationException e = assertThrows(OAuth2AuthenticationException.class,
				() -> service.loadUser(request("google")));

		assertEquals(SocialUserService.EMAIL_EXISTS, e.getError().getErrorCode());
		assertNull(memberMapper.findBySocial("google", "555"));
	}
}
