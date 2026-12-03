package com.forD.security.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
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
import com.forD.mail.EmailCodeService;
import com.forD.mail.EmailCodeService.CheckResult;
import com.forD.mail.EmailCodeService.SendResult;
import com.forD.mail.MailService;
import com.forD.mapper.EmailCodeMapper;
import com.forD.mapper.MemberAuthMapper;
import com.forD.mapper.MemberMapper;
import com.forD.security.domain.CustomUser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentCaptor;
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

//실제 MySQL 에 대고 소셜 가입/연결과 이메일 인증번호 SQL 을 확인하는 테스트.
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
	private EmailCodeMapper emailCodeMapper;
	@Autowired
	private PasswordEncoder passwordEncoder;
	@Autowired
	private SocialLinkSession linkSession;
	@Autowired
	private SocialAccountService socialAccounts;
	@Autowired
	private MailService mailService;

	private SocialUserService serviceReturning(Map<String, Object> attributes, String nameKey) {
		return new SocialUserService(
				request -> new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("OAUTH2_USER")), attributes, nameKey),
				memberMapper, authMapper, passwordEncoder, linkSession, mailService);
	}

	private Map<String, Object> google(String sub, String email, boolean verified) {
		return Map.of("sub", sub, "name", "길동", "email", email, "email_verified", verified);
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
	private void localMember(String userid, String rawPassword, String email, boolean emailVerified) {
		MemberVO local = new MemberVO();
		local.setUserid(userid);
		local.setUserpw(passwordEncoder.encode(rawPassword));
		local.setUname("기존회원");
		local.setUserEmail(email);
		local.setEmailVerified(emailVerified);
		memberMapper.signUp(local);
		AuthVO auth = new AuthVO();
		auth.setUserid(userid);
		auth.setAuth("ROLE_USER");
		authMapper.signUp(auth);
	}

	private MockHttpSession sessionWaitingFor(String providerId, String userid, String email) {
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(SocialLinkSession.PENDING, PendingSocialLink.of("google", providerId, userid, "길동", email));
		return session;
	}

	// ---------- 소셜 가입 ----------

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
		assertFalse(saved.isEmailVerified());
		assertTrue(saved.isSocial());
		assertEquals(List.of("kakao"), memberMapper.findSocialProviders("kakao_987654321"));
	}

	@Test
	void socialSignUpKeepsTheProvidersEmailVerification() {
		serviceReturning(google("700", "fresh@example.com", true), "sub").loadUser(request("google"));

		assertTrue(memberMapper.read("google_700").isEmailVerified());
	}

	// ---------- 같은 이메일의 기존 회원 ----------

	@Test
	void emailVerifiedOnBothSidesIsLinkedWithoutAPassword() {
		localMember("verified01", "passw0rd!", "both@example.com", true);

		CustomUser user = (CustomUser) serviceReturning(google("701", "both@example.com", true), "sub").loadUser(request("google"));

		assertEquals("verified01", user.getUsername());
		assertEquals("verified01", memberMapper.findBySocial("google", "701").getUserid());
		assertNull(memberMapper.read("google_701"));
	}

	@Test
	void unverifiedLocalMemberIsLinkedOnlyAfterThePasswordIsConfirmed() throws Exception {
		localMember("localmember1", "passw0rd!", "link-me@example.com", false);
		SocialUserService service = serviceReturning(google("555", "link-me@example.com", true), "sub");

		//소셜 로그인만으로는 들어가지 못하고, 가입도 연결도 되지 않는다
		OAuth2AuthenticationException e = assertThrows(OAuth2AuthenticationException.class,
				() -> service.loadUser(request("google")));
		assertEquals(SocialUserService.LINK_REQUIRED, e.getError().getErrorCode());
		assertNull(memberMapper.findBySocial("google", "555"));

		MockHttpSession session = sessionWaitingFor("555", "localmember1", "link-me@example.com");

		//확인 화면에는 아이디 일부만 보인다
		mvc.perform(get("/social/link").session(session))
				.andExpect(status().isOk())
				.andExpect(model().attribute("maskedUserid", "lo**********"));

		//틀린 비밀번호: 연결되지 않고 로그인도 되지 않는다
		mvc.perform(post("/social/link").session(session).with(csrf()).param("password", "wrong-pass1!"))
				.andExpect(status().isOk())
				.andExpect(unauthenticated());
		assertNull(memberMapper.findBySocial("google", "555"));

		//맞는 비밀번호: 연결하고 그 회원으로 로그인된다. 이메일도 인증된 것으로 바뀐다
		mvc.perform(post("/social/link").session(session).with(csrf()).param("password", "passw0rd!"))
				.andExpect(redirectedUrl("/"))
				.andExpect(authenticated().withUsername("localmember1"));
		assertEquals("localmember1", memberMapper.findBySocial("google", "555").getUserid());
		assertTrue(memberMapper.read("localmember1").isEmailVerified());
		assertNull(session.getAttribute(SocialLinkSession.PENDING));

		//다음부터는 소셜 로그인만으로 같은 회원으로 들어간다
		assertEquals("localmember1", ((CustomUser) service.loadUser(request("google"))).getUsername());
	}

	@Test
	void fiveWrongPasswordsCancelTheWaitingLink() throws Exception {
		localMember("localmember2", "passw0rd!", "five@example.com", false);
		MockHttpSession session = sessionWaitingFor("556", "localmember2", "five@example.com");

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
	void ownerOfTheEmailCanStartANewAccountInsteadOfLinking() throws Exception {
		//누군가 내 이메일로 먼저 가입해 둔(인증되지 않은) 계정이 있는 경우
		localMember("squatter01", "passw0rd!", "mine@example.com", false);
		MockHttpSession session = sessionWaitingFor("560", "squatter01", "mine@example.com");

		mvc.perform(post("/social/link/new").session(session).with(csrf()))
				.andExpect(redirectedUrl("/"))
				.andExpect(authenticated().withUsername("google_560"));

		//새 계정이 만들어지고 기존 계정에는 아무것도 연결되지 않는다
		MemberVO created = memberMapper.read("google_560");
		assertTrue(created.isEmailVerified());
		assertEquals("mine@example.com", created.getUserEmail());
		assertEquals(List.of(), memberMapper.findSocialProviders("squatter01"));

		//그 뒤로 다른 서비스로 같은 이메일이 들어오면, 인증된 쪽(새 계정)에 연결된다
		Map<String, Object> kakao = Map.of("id", 561L, "kakao_account",
				Map.of("email", "mine@example.com", "is_email_valid", true, "is_email_verified", true));
		assertEquals("google_560", ((CustomUser) serviceReturning(kakao, "id").loadUser(request("kakao"))).getUsername());
	}

	@Test
	void unverifiedProviderEmailBlocksSignUpWithoutOfferingToLink() {
		localMember("localmember3", "passw0rd!", "dup-check@example.com", true);

		OAuth2AuthenticationException e = assertThrows(OAuth2AuthenticationException.class,
				() -> serviceReturning(google("557", "dup-check@example.com", false), "sub").loadUser(request("google")));

		assertEquals(SocialUserService.EMAIL_EXISTS, e.getError().getErrorCode());
		assertNull(memberMapper.findBySocial("google", "557"));
	}

	// ---------- 마이페이지 ----------

	@Test
	void memberCanLinkAndUnlinkFromMyPage() throws Exception {
		localMember("localmember4", "passw0rd!", "mypage@example.com", false);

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
		localMember("localmember5", "passw0rd!", "gone@example.com", false);
		memberMapper.linkSocial("localmember5", "google", "559");

		memberMapper.remove("localmember5");

		assertNull(memberMapper.findBySocial("google", "559"));
	}

	// ---------- 이메일 인증 ----------

	//실제 메일은 보내지 않고, 보내려던 인증번호를 가로채서 돌려준다
	private EmailCodeService emailCodesCapturing(ArgumentCaptor<String> code) {
		MailService fakeMail = mock(MailService.class);
		when(fakeMail.isEnabled()).thenReturn(true);
		when(fakeMail.sendCode(anyString(), anyString(), code.capture(), anyInt())).thenReturn(true);
		return new EmailCodeService(emailCodeMapper, fakeMail, passwordEncoder);
	}

	@Test
	void emailCodeIsStoredCheckedAndUsedOnlyOnce() {
		ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
		EmailCodeService emailCodes = emailCodesCapturing(code);

		assertEquals(SendResult.SENT, emailCodes.send("code@example.com", EmailCodeService.SIGNUP));
		//바로 다시 요청하면 보내지 않는다
		assertEquals(SendResult.TOO_SOON, emailCodes.send("code@example.com", EmailCodeService.SIGNUP));

		String wrong = code.getValue().equals("000000") ? "111111" : "000000";
		assertEquals(CheckResult.WRONG, emailCodes.check("code@example.com", EmailCodeService.SIGNUP, wrong));
		assertEquals(1, emailCodeMapper.find("code@example.com", EmailCodeService.SIGNUP).getFailures());
		//다른 용도로는 통하지 않는다
		assertEquals(CheckResult.EXPIRED, emailCodes.check("code@example.com", EmailCodeService.RESET, code.getValue()));

		assertEquals(CheckResult.OK, emailCodes.check("code@example.com", EmailCodeService.SIGNUP, code.getValue()));
		//한 번 쓴 번호는 다시 쓸 수 없다
		assertEquals(CheckResult.EXPIRED, emailCodes.check("code@example.com", EmailCodeService.SIGNUP, code.getValue()));
	}

	@Test
	void fiveWrongCodesKillTheCode() {
		ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
		EmailCodeService emailCodes = emailCodesCapturing(code);
		emailCodes.send("five-codes@example.com", EmailCodeService.RESET);
		String wrong = code.getValue().equals("000000") ? "111111" : "000000";

		for (int i = 0; i < EmailCodeService.MAX_ATTEMPTS; i++) {
			assertEquals(CheckResult.WRONG, emailCodes.check("five-codes@example.com", EmailCodeService.RESET, wrong));
		}
		assertEquals(CheckResult.EXPIRED, emailCodes.check("five-codes@example.com", EmailCodeService.RESET, code.getValue()));
	}

	@Test
	void wrongGuessesNeverLockTheAddressANewCodeStartsFresh() {
		//남이 일부러 틀려도 그 이메일이 잠기지는 않는다. 번호를 다시 받으면 새 번호로 정상 진행된다
		ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
		EmailCodeService emailCodes = emailCodesCapturing(code);
		emailCodes.send("fresh-start@example.com", EmailCodeService.RESET);
		for (int i = 0; i < EmailCodeService.MAX_ATTEMPTS; i++) {
			emailCodes.check("fresh-start@example.com", EmailCodeService.RESET, "00000000");
		}
		assertEquals(CheckResult.EXPIRED, emailCodes.check("fresh-start@example.com", EmailCodeService.RESET, code.getValue()));

		//1분이 지난 것처럼 발송 시각만 뒤로 돌린 뒤 다시 받는다
		emailCodeMapper.replaceIfOlderThan("fresh-start@example.com", EmailCodeService.RESET, "x",
				new java.util.Date(System.currentTimeMillis() + 600_000), new java.util.Date(System.currentTimeMillis() - 120_000),
				new java.util.Date(System.currentTimeMillis() + 86_400_000));
		assertEquals(SendResult.SENT, emailCodes.send("fresh-start@example.com", EmailCodeService.RESET));
		assertEquals(0, emailCodeMapper.find("fresh-start@example.com", EmailCodeService.RESET).getFailures());
		assertEquals(CheckResult.OK, emailCodes.check("fresh-start@example.com", EmailCodeService.RESET, code.getValue()));
	}

	@Test
	void newCodeIsStoredOnlyWhenTheLastOneIsOldEnough() {
		java.util.Date now = new java.util.Date();
		java.util.Date expires = new java.util.Date(now.getTime() + 600_000);
		java.util.Date aMinuteAgo = new java.util.Date(now.getTime() - 60_000);

		//처음: 바꿀 줄이 없고, 새로 넣는 것은 한 번만 된다
		assertEquals(0, emailCodeMapper.replaceIfOlderThan("gap@example.com", "signup", "h1", expires, now, aMinuteAgo));
		assertEquals(1, emailCodeMapper.insertIfAbsent("gap@example.com", "signup", "h1", expires, now));
		assertEquals(0, emailCodeMapper.insertIfAbsent("gap@example.com", "signup", "h2", expires, now));

		//방금 보낸 번호는 바뀌지 않는다
		assertEquals(0, emailCodeMapper.replaceIfOlderThan("gap@example.com", "signup", "h3", expires, now, aMinuteAgo));
		assertEquals("h1", emailCodeMapper.find("gap@example.com", "signup").getCodeHash());

		//1분이 지난 뒤에는 바뀌고, 시도 횟수도 새로 시작한다
		emailCodeMapper.claimAttempt("gap@example.com", "signup", 5, now);
		java.util.Date later = new java.util.Date(now.getTime() + 61_000);
		assertEquals(1, emailCodeMapper.replaceIfOlderThan("gap@example.com", "signup", "h4",
				new java.util.Date(later.getTime() + 600_000), later, new java.util.Date(later.getTime() - 60_000)));
		assertEquals("h4", emailCodeMapper.find("gap@example.com", "signup").getCodeHash());
		assertEquals(0, emailCodeMapper.find("gap@example.com", "signup").getFailures());
	}

	@Test
	void verificationIsRecordedOnlyForTheEmailThatWasProven() {
		localMember("localmember7", "passw0rd!", "current@example.com", false);

		//확인된 주소가 지금 회원의 주소와 다르면 인증 표시를 하지 않는다
		assertEquals(0, memberMapper.markEmailVerified("localmember7", "proven-but-old@example.com"));
		assertFalse(memberMapper.read("localmember7").isEmailVerified());

		assertEquals(1, memberMapper.markEmailVerified("localmember7", "current@example.com"));
		assertTrue(memberMapper.read("localmember7").isEmailVerified());
	}

	@Test
	void onlyVerifiedMembersAreCountedAsHoldingAnEmail() {
		localMember("squatter02", "passw0rd!", "held@example.com", false);
		assertEquals(0, memberMapper.countVerifiedEmail("held@example.com"));

		localMember("owner02", "passw0rd!", "held@example.com", true);
		assertEquals(1, memberMapper.countVerifiedEmail("held@example.com"));

		//인증 여부를 가리지 않는 쪽은 둘 다 센다
		MemberVO probe = new MemberVO();
		probe.setUserEmail("held@example.com");
		assertEquals(2, memberMapper.emailDupliChk(probe));
	}

	@Test
	void changingTheEmailClearsItsVerification() {
		localMember("localmember6", "passw0rd!", "old@example.com", true);
		MemberVO change = new MemberVO();
		change.setUserid("localmember6");

		//닉네임만 바꾸면 인증이 유지된다
		change.setUname("새닉네임");
		change.setUserEmail("old@example.com");
		memberMapper.modifyByUser(change);
		assertTrue(memberMapper.read("localmember6").isEmailVerified());

		//이메일을 바꾸면 다시 인증해야 한다
		change.setUserEmail("new@example.com");
		memberMapper.modifyByUser(change);
		MemberVO changed = memberMapper.read("localmember6");
		assertEquals("new@example.com", changed.getUserEmail());
		assertFalse(changed.isEmailVerified());

		memberMapper.markEmailVerified("localmember6", "new@example.com");
		assertTrue(memberMapper.read("localmember6").isEmailVerified());
	}

	@Test
	void socialLinkNoticeGoesToTheMembersEmail() {
		localMember("verified02", "passw0rd!", "notice@example.com", true);
		MailService fakeMail = mock(MailService.class);
		SocialUserService service = new SocialUserService(
				request -> new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("OAUTH2_USER")),
						google("702", "notice@example.com", true), "sub"),
				memberMapper, authMapper, passwordEncoder, linkSession, fakeMail);

		service.loadUser(request("google"));

		verify(fakeMail).sendSocialLinkedNotice(eq("notice@example.com"), eq("verified02"), eq("Google"));
	}
}
