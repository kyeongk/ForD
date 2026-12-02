package com.forD.security.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.forD.domain.AuthVO;
import com.forD.domain.MemberVO;
import com.forD.mapper.MemberAuthMapper;
import com.forD.mapper.MemberMapper;
import com.forD.security.domain.CustomUser;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

class SocialUserServiceTests {

	//세션 대신 메모리에 담아 두는 가짜
	static class FakeLinkSession extends SocialLinkSession {
		String intent;
		String linked;
		PendingSocialLink pending;

		@Override public void startLink(String userid) { intent = userid; }
		@Override public String takeLinkIntent() { String value = intent; intent = null; return value; }
		@Override public void markLinked(String provider) { linked = provider; }
		@Override public String takeLinked() { String value = linked; linked = null; return value; }
		@Override public void savePending(PendingSocialLink value) { pending = value; }
		@Override public PendingSocialLink getPending() { return pending; }
		@Override public void clearPending() { pending = null; }
	}

	private MemberMapper memberMapper;
	private MemberAuthMapper authMapper;
	private FakeLinkSession linkSession;
	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

	@BeforeEach
	void setUp() {
		memberMapper = mock(MemberMapper.class);
		authMapper = mock(MemberAuthMapper.class);
		linkSession = new FakeLinkSession();
		when(memberMapper.findByEmail(anyString())).thenReturn(List.of());
		when(memberMapper.findSocialProviders(anyString())).thenReturn(List.of());
	}

	@AfterEach
	void clearLogin() {
		SecurityContextHolder.clearContext();
	}

	//제공자가 attributes 를 내려준 것처럼 동작하는 서비스
	private SocialUserService serviceReturning(Map<String, Object> attributes, String nameKey) {
		OAuth2User fromProvider = new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("OAUTH2_USER")), attributes, nameKey);
		return new SocialUserService(request -> fromProvider, memberMapper, authMapper, passwordEncoder, linkSession);
	}

	private Map<String, Object> google(String sub, String email, boolean verified) {
		Map<String, Object> attributes = new HashMap<>();
		attributes.put("sub", sub);
		attributes.put("name", "홍길동");
		if (email != null) {
			attributes.put("email", email);
			attributes.put("email_verified", verified);
		}
		return attributes;
	}

	private OAuth2UserRequest request(String provider) {
		ClientRegistration registration = ClientRegistration.withRegistrationId(provider)
				.clientId("id").clientSecret("secret")
				.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
				.redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
				.authorizationUri("https://example.com/auth").tokenUri("https://example.com/token")
				.userInfoUri("https://example.com/me").userNameAttributeName("id").build();
		OAuth2AccessToken token = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "token",
				Instant.now(), Instant.now().plusSeconds(60));
		return new OAuth2UserRequest(registration, token);
	}

	private MemberVO member(String userid, String signUpProvider) {
		MemberVO vo = new MemberVO();
		vo.setUserid(userid);
		vo.setUserpw("encoded");
		vo.setProvider(signUpProvider);
		AuthVO auth = new AuthVO();
		auth.setUserid(userid);
		auth.setAuth("ROLE_USER");
		vo.setAuthList(List.of(auth));
		return vo;
	}

	private void loginAs(String userid) {
		CustomUser user = new CustomUser(member(userid, null));
		SecurityContextHolder.getContext().setAuthentication(
				UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
	}

	private String failureCode(SocialUserService service, String provider) {
		return assertThrows(OAuth2AuthenticationException.class, () -> service.loadUser(request(provider)))
				.getError().getErrorCode();
	}

	// ---------- 로그인 ----------

	@Test
	void linkedAccountLogsInAsItsMember() {
		when(memberMapper.findBySocial("google", "111")).thenReturn(member("drama01", null));

		CustomUser user = (CustomUser) serviceReturning(google("111", "a@gmail.com", true), "sub").loadUser(request("google"));

		assertEquals("drama01", user.getUsername());
		assertEquals("drama01", user.getName());
		assertTrue(user.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_USER")));
		verify(memberMapper, never()).signUpSocial(any());
		verify(memberMapper, never()).linkSocial(any(), any(), any());
	}

	@Test
	void firstLoginCreatesAMemberLinkedToTheSocialAccount() {
		when(memberMapper.read("google_111")).thenReturn(member("google_111", "google"));

		CustomUser user = (CustomUser) serviceReturning(google("111", "a@gmail.com", true), "sub").loadUser(request("google"));

		ArgumentCaptor<MemberVO> saved = ArgumentCaptor.forClass(MemberVO.class);
		verify(memberMapper).signUpSocial(saved.capture());
		assertEquals("google_111", saved.getValue().getUserid());
		assertEquals("홍길동", saved.getValue().getUname());
		assertEquals("a@gmail.com", saved.getValue().getUserEmail());
		assertEquals("google", saved.getValue().getProvider());
		//비밀번호 자리에는 아무도 모르는 값의 해시가 들어간다
		assertTrue(saved.getValue().getUserpw().startsWith("$2"));
		verify(memberMapper).linkSocial("google_111", "google", "111");

		ArgumentCaptor<AuthVO> auth = ArgumentCaptor.forClass(AuthVO.class);
		verify(authMapper).signUp(auth.capture());
		assertEquals("ROLE_USER", auth.getValue().getAuth());
		assertEquals("google_111", user.getUsername());
	}

	@Test
	void kakaoProfileIsReadFromNestedAccount() {
		when(memberMapper.read("kakao_222")).thenReturn(member("kakao_222", "kakao"));
		Map<String, Object> attributes = Map.of("id", 222L,
				"kakao_account", Map.of("profile", Map.of("nickname", "길동")));

		serviceReturning(attributes, "id").loadUser(request("kakao"));

		ArgumentCaptor<MemberVO> saved = ArgumentCaptor.forClass(MemberVO.class);
		verify(memberMapper).signUpSocial(saved.capture());
		assertEquals("kakao_222", saved.getValue().getUserid());
		assertEquals("길동", saved.getValue().getUname());
		//카카오가 이메일을 주지 않으면 비워 두고, 같은 이메일 회원을 찾지도 않는다
		assertNull(saved.getValue().getUserEmail());
		verify(memberMapper, never()).findByEmail(any());
	}

	@Test
	void twoNewUsersGetDifferentUnusablePasswords() {
		when(memberMapper.read(anyString())).thenAnswer(call -> member(call.getArgument(0), "google"));

		serviceReturning(google("1", null, false), "sub").loadUser(request("google"));
		serviceReturning(google("2", null, false), "sub").loadUser(request("google"));

		ArgumentCaptor<MemberVO> saved = ArgumentCaptor.forClass(MemberVO.class);
		verify(memberMapper, times(2)).signUpSocial(saved.capture());
		assertNotEquals(saved.getAllValues().get(0).getUserpw(), saved.getAllValues().get(1).getUserpw());
	}

	// ---------- 같은 이메일의 기존 회원 ----------

	@Test
	void verifiedEmailOfALocalMemberAsksForPasswordInsteadOfMerging() {
		when(memberMapper.findByEmail("me@gmail.com")).thenReturn(List.of(member("drama01", null)));
		SocialUserService service = serviceReturning(google("111", "me@gmail.com", true), "sub");

		assertEquals(SocialUserService.LINK_REQUIRED, failureCode(service, "google"));

		//누구에게 무엇을 연결할지 기억해 두고, 아직 아무것도 연결하거나 가입시키지 않는다
		assertEquals("drama01", linkSession.pending.userid());
		assertEquals("google", linkSession.pending.provider());
		assertEquals("111", linkSession.pending.providerId());
		verify(memberMapper, never()).linkSocial(any(), any(), any());
		verify(memberMapper, never()).signUpSocial(any());
	}

	@Test
	void unverifiedEmailNeverOffersToLink() {
		when(memberMapper.findByEmail("me@gmail.com")).thenReturn(List.of(member("drama01", null)));
		SocialUserService service = serviceReturning(google("111", "me@gmail.com", false), "sub");

		assertEquals(SocialUserService.EMAIL_EXISTS, failureCode(service, "google"));
		assertNull(linkSession.pending);
		verify(memberMapper, never()).signUpSocial(any());
	}

	@Test
	void kakaoEmailCountsAsVerifiedOnlyWhenKakaoSaysSo() {
		when(memberMapper.findByEmail("me@kakao.com")).thenReturn(List.of(member("drama01", null)));

		Map<String, Object> unverified = Map.of("id", 1L, "kakao_account",
				Map.of("email", "me@kakao.com", "is_email_valid", true, "is_email_verified", false));
		assertEquals(SocialUserService.EMAIL_EXISTS, failureCode(serviceReturning(unverified, "id"), "kakao"));

		Map<String, Object> verified = Map.of("id", 1L, "kakao_account",
				Map.of("email", "me@kakao.com", "is_email_valid", true, "is_email_verified", true));
		assertEquals(SocialUserService.LINK_REQUIRED, failureCode(serviceReturning(verified, "id"), "kakao"));
	}

	@Test
	void sameEmailOfASocialOnlyMemberCannotBeConfirmedByPassword() {
		//카카오로 가입한(비밀번호 없는) 회원과 이메일이 같은 구글 계정
		when(memberMapper.findByEmail("me@gmail.com")).thenReturn(List.of(member("kakao_9", "kakao")));
		SocialUserService service = serviceReturning(google("111", "me@gmail.com", true), "sub");

		assertEquals(SocialUserService.EMAIL_EXISTS, failureCode(service, "google"));
		assertNull(linkSession.pending);
	}

	@Test
	void emailSharedByTwoMembersIsNotGuessed() {
		when(memberMapper.findByEmail("me@gmail.com")).thenReturn(List.of(member("drama01", null), member("drama02", null)));
		SocialUserService service = serviceReturning(google("111", "me@gmail.com", true), "sub");

		assertEquals(SocialUserService.EMAIL_EXISTS, failureCode(service, "google"));
		assertNull(linkSession.pending);
	}

	// ---------- 마이페이지에서 연결 ----------

	@Test
	void loggedInMemberWhoStartedLinkingGetsTheAccountLinked() {
		loginAs("drama01");
		linkSession.startLink("drama01");
		when(memberMapper.read("drama01")).thenReturn(member("drama01", null));
		//다른 사람의 이메일과 같더라도 연결에는 상관없다(이미 본인으로 로그인되어 있으므로)
		when(memberMapper.findByEmail(anyString())).thenReturn(List.of(member("someone", null)));

		CustomUser user = (CustomUser) serviceReturning(google("111", "other@gmail.com", false), "sub").loadUser(request("google"));

		verify(memberMapper).linkSocial("drama01", "google", "111");
		assertEquals("drama01", user.getUsername());
		assertEquals("google", linkSession.linked);
		verify(memberMapper, never()).signUpSocial(any());
	}

	@Test
	void accountLinkedToAnotherMemberCannotBeTaken() {
		loginAs("drama01");
		linkSession.startLink("drama01");
		when(memberMapper.findBySocial("google", "111")).thenReturn(member("someone", null));

		assertEquals(SocialUserService.ALREADY_LINKED, failureCode(serviceReturning(google("111", null, false), "sub"), "google"));
		verify(memberMapper, never()).linkSocial(any(), any(), any());
	}

	@Test
	void memberCannotLinkTwoAccountsOfTheSameProvider() {
		loginAs("drama01");
		linkSession.startLink("drama01");
		when(memberMapper.findSocialProviders("drama01")).thenReturn(List.of("google"));

		assertEquals(SocialUserService.PROVIDER_IN_USE, failureCode(serviceReturning(google("222", null, false), "sub"), "google"));
		verify(memberMapper, never()).linkSocial(any(), any(), any());
	}

	@Test
	void linkIntentOfAnotherSessionUserIsIgnored() {
		//연결을 시작한 사람과 지금 로그인된 사람이 다르면 연결하지 않고 평소 로그인으로 처리한다
		loginAs("drama02");
		linkSession.startLink("drama01");
		when(memberMapper.read("google_111")).thenReturn(member("google_111", "google"));

		CustomUser user = (CustomUser) serviceReturning(google("111", null, false), "sub").loadUser(request("google"));

		assertEquals("google_111", user.getUsername());
		verify(memberMapper, never()).linkSocial("drama01", "google", "111");
		assertNull(linkSession.linked);
	}

	@Test
	void rememberMeSessionCannotLinkAnAccount() {
		//"로그인 유지" 쿠키만으로 들어온 상태에서는 로그인 수단을 추가하지 않는다
		CustomUser remembered = new CustomUser(member("drama01", null));
		SecurityContextHolder.getContext().setAuthentication(
				new org.springframework.security.authentication.RememberMeAuthenticationToken("key", remembered, remembered.getAuthorities()));
		linkSession.startLink("drama01");
		when(memberMapper.read("google_111")).thenReturn(member("google_111", "google"));

		serviceReturning(google("111", null, false), "sub").loadUser(request("google"));

		verify(memberMapper, never()).linkSocial("drama01", "google", "111");
		assertNull(linkSession.linked);
	}

	@Test
	void linkIntentWithoutLoginIsIgnored() {
		linkSession.startLink("drama01");
		when(memberMapper.read("google_111")).thenReturn(member("google_111", "google"));

		CustomUser user = (CustomUser) serviceReturning(google("111", null, false), "sub").loadUser(request("google"));

		assertEquals("google_111", user.getUsername());
		verify(memberMapper, never()).linkSocial("drama01", "google", "111");
	}

	// ---------- 닉네임 ----------

	@Test
	void displayNameFallsBackAndIsCutToColumnLength() {
		assertEquals("Google 사용자", SocialUserService.displayName(SocialProfile.of("google", Map.of("sub", "1"))));
		assertEquals("카카오 사용자", SocialUserService.displayName(SocialProfile.of("kakao", Map.of("id", 1))));

		String longName = "가나다라마바사아자차카타파하가나다라마바사아자차";
		String cut = SocialUserService.displayName(SocialProfile.of("google", Map.of("sub", "1", "name", longName)));
		assertEquals(20, cut.codePointCount(0, cut.length()));

		//이모지(문자 2개로 표현되는 글자)가 경계에서 반으로 잘리지 않는다
		String emojiName = "😀".repeat(25);
		String cutEmoji = SocialUserService.displayName(SocialProfile.of("google", Map.of("sub", "1", "name", emojiName)));
		assertEquals("😀".repeat(20), cutEmoji);
	}
}
