package com.forD.security.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.forD.domain.AuthVO;
import com.forD.domain.MemberVO;
import com.forD.mapper.MemberAuthMapper;
import com.forD.mapper.MemberMapper;
import com.forD.security.domain.CustomUser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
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

	private MemberMapper memberMapper;
	private MemberAuthMapper authMapper;
	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

	@BeforeEach
	void setUp() {
		memberMapper = mock(MemberMapper.class);
		authMapper = mock(MemberAuthMapper.class);
	}

	//제공자가 attributes 를 내려준 것처럼 동작하는 서비스
	private SocialUserService serviceReturning(Map<String, Object> attributes, String nameKey) {
		OAuth2User fromProvider = new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("OAUTH2_USER")), attributes, nameKey);
		return new SocialUserService(request -> fromProvider, memberMapper, authMapper, passwordEncoder);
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

	private MemberVO member(String userid, String provider, String providerId) {
		MemberVO vo = new MemberVO();
		vo.setUserid(userid);
		vo.setUserpw("encoded");
		vo.setProvider(provider);
		vo.setProviderId(providerId);
		AuthVO auth = new AuthVO();
		auth.setUserid(userid);
		auth.setAuth("ROLE_USER");
		vo.setAuthList(List.of(auth));
		return vo;
	}

	@Test
	void returningUserIsMatchedToTheExistingMember() {
		when(memberMapper.findBySocial("google", "111")).thenReturn(member("google_111", "google", "111"));
		SocialUserService service = serviceReturning(Map.of("sub", "111", "name", "홍길동", "email", "a@gmail.com"), "sub");

		CustomUser user = (CustomUser) service.loadUser(request("google"));

		assertEquals("google_111", user.getUsername());
		assertEquals("google_111", user.getName());
		assertTrue(user.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_USER")));
		verify(memberMapper, never()).signUpSocial(any());
	}

	@Test
	void firstLoginCreatesAMemberWithUserRole() {
		when(memberMapper.findBySocial("google", "111")).thenReturn(null, member("google_111", "google", "111"));
		when(memberMapper.emailDupliChk(any())).thenReturn(0);
		SocialUserService service = serviceReturning(Map.of("sub", "111", "name", "홍길동", "email", "a@gmail.com"), "sub");

		CustomUser user = (CustomUser) service.loadUser(request("google"));

		ArgumentCaptor<MemberVO> saved = ArgumentCaptor.forClass(MemberVO.class);
		verify(memberMapper).signUpSocial(saved.capture());
		assertEquals("google_111", saved.getValue().getUserid());
		assertEquals("홍길동", saved.getValue().getUname());
		assertEquals("a@gmail.com", saved.getValue().getUserEmail());
		assertEquals("google", saved.getValue().getProvider());
		assertEquals("111", saved.getValue().getProviderId());
		//비밀번호 자리에는 아무도 모르는 값의 해시가 들어간다
		assertTrue(saved.getValue().getUserpw().startsWith("$2"));

		ArgumentCaptor<AuthVO> auth = ArgumentCaptor.forClass(AuthVO.class);
		verify(authMapper).signUp(auth.capture());
		assertEquals("google_111", auth.getValue().getUserid());
		assertEquals("ROLE_USER", auth.getValue().getAuth());
		assertEquals("google_111", user.getUsername());
	}

	@Test
	void kakaoProfileIsReadFromNestedAccount() {
		when(memberMapper.findBySocial("kakao", "222")).thenReturn(null, member("kakao_222", "kakao", "222"));
		Map<String, Object> attributes = Map.of("id", 222L,
				"kakao_account", Map.of("profile", Map.of("nickname", "길동")));
		SocialUserService service = serviceReturning(attributes, "id");

		service.loadUser(request("kakao"));

		ArgumentCaptor<MemberVO> saved = ArgumentCaptor.forClass(MemberVO.class);
		verify(memberMapper).signUpSocial(saved.capture());
		assertEquals("kakao_222", saved.getValue().getUserid());
		assertEquals("길동", saved.getValue().getUname());
		//카카오가 이메일을 주지 않으면 비워 두고, 이메일 중복 검사도 하지 않는다
		assertNull(saved.getValue().getUserEmail());
		verify(memberMapper, never()).emailDupliChk(any());
	}

	@Test
	void sameEmailAsAnExistingMemberIsRejectedInsteadOfMerged() {
		when(memberMapper.findBySocial("google", "111")).thenReturn(null);
		when(memberMapper.emailDupliChk(any())).thenReturn(1);
		SocialUserService service = serviceReturning(Map.of("sub", "111", "name", "홍길동", "email", "taken@gmail.com"), "sub");

		OAuth2AuthenticationException e = assertThrows(OAuth2AuthenticationException.class,
				() -> service.loadUser(request("google")));

		assertEquals(SocialUserService.EMAIL_EXISTS, e.getError().getErrorCode());
		verify(memberMapper, never()).signUpSocial(any());
	}

	@Test
	void twoNewUsersGetDifferentUnusablePasswords() {
		when(memberMapper.findBySocial(any(), any())).thenReturn(null);
		ArgumentCaptor<MemberVO> saved = ArgumentCaptor.forClass(MemberVO.class);
		//가입 후 다시 읽는 단계에서 null 이 돌아와 예외가 나지만, 저장하려던 값만 확인하면 된다
		try { serviceReturning(Map.of("sub", "1"), "sub").loadUser(request("google")); } catch (RuntimeException ignored) { }
		try { serviceReturning(Map.of("sub", "2"), "sub").loadUser(request("google")); } catch (RuntimeException ignored) { }

		verify(memberMapper, org.mockito.Mockito.times(2)).signUpSocial(saved.capture());
		assertNotEquals(saved.getAllValues().get(0).getUserpw(), saved.getAllValues().get(1).getUserpw());
	}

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
