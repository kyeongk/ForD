package com.forD.security.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.forD.domain.AuthVO;
import com.forD.domain.MemberVO;
import com.forD.mapper.MemberAuthMapper;
import com.forD.mapper.MemberMapper;
import com.forD.security.domain.CustomUser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

//실제 MySQL 에 대고 소셜 가입/연결을 확인하는 테스트.
//DB 가 있어야 해서 평소 빌드에서는 건너뛰고, 환경변수 FORD_DB_IT=true 를 줬을 때만 돈다.
//(FORD_DB_URL 등 접속 정보도 함께 필요. 테스트가 넣은 데이터는 끝나면 되돌린다)
@SpringBootTest(properties = {
		"ford.oauth.google.client-id=test-google-id",
		"ford.oauth.google.client-secret=test-google-secret" })
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named = "FORD_DB_IT", matches = "true")
class SocialSignUpDbTests {

	@Autowired
	private MockMvc mvc;
	@Autowired
	private MemberMapper memberMapper;
	@Autowired
	private MemberAuthMapper authMapper;
	@Autowired
	private PasswordEncoder passwordEncoder;
	@Autowired
	private SocialLinkSession linkSession;
	@Autowired
	private SocialAccountService socialAccounts;

	private SocialUserService serviceReturning(Map<String, Object> attributes, String nameKey) {
		return new SocialUserService(
				request -> new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("OAUTH2_USER")), attributes, nameKey),
				memberMapper, authMapper, passwordEncoder, linkSession);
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

	//아이디/비밀번호로 가입한 기존 회원
	private void localMember(String userid, String rawPassword, String email) {
		MemberVO local = new MemberVO();
		local.setUserid(userid);
		local.setUserpw(passwordEncoder.encode(rawPassword));
		local.setUname("기존회원");
		local.setUserEmail(email);
		memberMapper.signUp(local);
		AuthVO auth = new AuthVO();
		auth.setUserid(userid);
		auth.setAuth("ROLE_USER");
		authMapper.signUp(auth);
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
		assertEquals(List.of("kakao"), memberMapper.findSocialProviders("kakao_987654321"));
	}

	@Test
	void verifiedEmailOfALocalMemberIsLinkedOnlyAfterThePasswordIsConfirmed() throws Exception {
		localMember("localmember1", "passw0rd!", "link-me@example.com");
		SocialUserService service = serviceReturning(
				Map.of("sub", "555", "name", "길동", "email", "link-me@example.com", "email_verified", true), "sub");

		//소셜 로그인만으로는 들어가지 못하고, 가입도 연결도 되지 않는다
		OAuth2AuthenticationException e = assertThrows(OAuth2AuthenticationException.class,
				() -> service.loadUser(request("google")));
		assertEquals(SocialUserService.LINK_REQUIRED, e.getError().getErrorCode());
		assertNull(memberMapper.findBySocial("google", "555"));

		MockHttpSession session = new MockHttpSession();
		session.setAttribute(SocialLinkSession.PENDING, PendingSocialLink.of("google", "555", "localmember1"));

		//확인 화면에는 아이디 일부만 보인다
		mvc.perform(get("/social/link").session(session))
				.andExpect(status().isOk())
				.andExpect(model().attribute("maskedUserid", "lo**********"));

		//틀린 비밀번호: 연결되지 않고 로그인도 되지 않는다
		mvc.perform(post("/social/link").session(session).with(csrf()).param("password", "wrong-pass1!"))
				.andExpect(status().isOk())
				.andExpect(unauthenticated());
		assertNull(memberMapper.findBySocial("google", "555"));

		//맞는 비밀번호: 연결하고 그 회원으로 로그인된다
		mvc.perform(post("/social/link").session(session).with(csrf()).param("password", "passw0rd!"))
				.andExpect(redirectedUrl("/"))
				.andExpect(authenticated().withUsername("localmember1"));
		assertEquals("localmember1", memberMapper.findBySocial("google", "555").getUserid());
		assertNull(session.getAttribute(SocialLinkSession.PENDING));

		//다음부터는 소셜 로그인만으로 같은 회원으로 들어간다
		assertEquals("localmember1", ((CustomUser) service.loadUser(request("google"))).getUsername());
	}

	@Test
	void fiveWrongPasswordsCancelTheWaitingLink() throws Exception {
		localMember("localmember2", "passw0rd!", "five@example.com");
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(SocialLinkSession.PENDING, PendingSocialLink.of("google", "556", "localmember2"));

		for (int i = 1; i < PendingSocialLink.MAX_FAILURES; i++) {
			mvc.perform(post("/social/link").session(session).with(csrf()).param("password", "wrong-pass1!"))
					.andExpect(status().isOk());
		}
		mvc.perform(post("/social/link").session(session).with(csrf()).param("password", "wrong-pass1!"))
				.andExpect(redirectedUrl("/customLogin?socialError=fail"));

		//이후에는 맞는 비밀번호를 넣어도 연결되지 않는다(처음부터 다시 해야 한다)
		mvc.perform(post("/social/link").session(session).with(csrf()).param("password", "passw0rd!"))
				.andExpect(redirectedUrl("/customLogin"));
		assertNull(memberMapper.findBySocial("google", "556"));
	}

	@Test
	void unverifiedEmailOfAMemberBlocksSignUpWithoutOfferingToLink() {
		localMember("localmember3", "passw0rd!", "dup-check@example.com");
		SocialUserService service = serviceReturning(
				Map.of("sub", "557", "name", "새 사용자", "email", "dup-check@example.com", "email_verified", false), "sub");

		OAuth2AuthenticationException e = assertThrows(OAuth2AuthenticationException.class,
				() -> service.loadUser(request("google")));

		assertEquals(SocialUserService.EMAIL_EXISTS, e.getError().getErrorCode());
		assertNull(memberMapper.findBySocial("google", "557"));
	}

	@Test
	void memberCanLinkAndUnlinkFromMyPage() throws Exception {
		localMember("localmember4", "passw0rd!", "mypage@example.com");

		//연결 전: 마이페이지에 연결된 계정이 없다
		mvc.perform(get("/member/myInfo").with(user("localmember4").roles("USER")))
				.andExpect(status().isOk())
				.andExpect(model().attribute("socialLinks", List.of()))
				.andExpect(model().attribute("ownInfo", true));

		//"연결하기": 누가 연결하는지 세션에 남기고 제공자로 보낸다
		MockHttpSession session = new MockHttpSession();
		mvc.perform(post("/member/social/link/google").session(session).with(user("localmember4").roles("USER")).with(csrf()))
				.andExpect(redirectedUrl("/oauth2/authorization/google"));
		assertEquals("localmember4", session.getAttribute(SocialLinkSession.INTENT));

		//제공자에서 돌아온 뒤의 처리(연결)는 서비스로 직접 확인한다
		memberMapper.linkSocial("localmember4", "google", "558");
		mvc.perform(get("/member/myInfo").param("social", "linked").with(user("localmember4").roles("USER")))
				.andExpect(model().attribute("socialLinks", List.of("google")))
				.andExpect(model().attribute("socialMessage", "소셜 계정이 연결되었습니다."));

		//"연결 해제"
		mvc.perform(post("/member/social/unlink/google").with(user("localmember4").roles("USER")).with(csrf()))
				.andExpect(redirectedUrl("/member/myInfo?social=unlinked"));
		assertEquals(List.of(), socialAccounts.linkedProviders("localmember4"));
		assertNull(memberMapper.findBySocial("google", "558"));
	}

	@Test
	void deletingAMemberRemovesItsSocialLinks() {
		localMember("localmember5", "passw0rd!", "gone@example.com");
		memberMapper.linkSocial("localmember5", "google", "559");

		memberMapper.remove("localmember5");

		assertNull(memberMapper.findBySocial("google", "559"));
	}
}
