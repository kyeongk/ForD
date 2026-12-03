package com.forD.security.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import com.forD.domain.MemberVO;
import com.forD.mapper.MemberMapper;
import com.forD.security.social.SocialAccountService.LinkResult;
import com.forD.security.social.SocialAccountService.UnlinkResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class SocialAccountServiceTests {

	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
	private MemberMapper memberMapper;
	private SocialAccountService service;
	private com.forD.mail.MailService mailService;

	@BeforeEach
	void setUp() {
		memberMapper = mock(MemberMapper.class);
		mailService = mock(com.forD.mail.MailService.class);
		service = new SocialAccountService(memberMapper, passwordEncoder, mailService);
		when(memberMapper.findSocialProviders("drama01")).thenReturn(List.of());
	}

	private MemberVO member(String userid, String rawPassword, String signUpProvider) {
		MemberVO vo = new MemberVO();
		vo.setUserid(userid);
		vo.setUserpw(passwordEncoder.encode(rawPassword));
		vo.setProvider(signUpProvider);
		vo.setUserEmail("me@gmail.com");
		return vo;
	}

	private PendingSocialLink pending() {
		return PendingSocialLink.of("google", "111", "drama01", "길동", "me@gmail.com");
	}

	@Test
	void correctPasswordLinksTheWaitingAccount() {
		when(memberMapper.read("drama01")).thenReturn(member("drama01", "passw0rd!", null));

		assertEquals(LinkResult.LINKED, service.confirmLink(pending(), "passw0rd!"));
		verify(memberMapper).linkSocial("drama01", "google", "111");
	}

	@Test
	void linkingMarksOnlyTheProvenEmailAsVerified() {
		when(memberMapper.read("drama01")).thenReturn(member("drama01", "passw0rd!", null));

		service.confirmLink(pending(), "passw0rd!");

		//제공자가 확인해 준 바로 그 이메일에 대해서만 인증 표시를 요청한다
		verify(memberMapper).markEmailVerified("drama01", "me@gmail.com");
	}

	@Test
	void emailChangedWhileWaitingCancelsTheLink() {
		//연결을 기다리는 사이에 회원의 이메일을 다른 주소로 바꾼 경우:
		//확인되지 않은 새 주소가 인증된 것처럼 기록되면 안 되므로, 맞는 비밀번호를 넣어도 연결하지 않는다
		MemberVO changed = member("drama01", "passw0rd!", null);
		changed.setUserEmail("someone-else@example.com");
		when(memberMapper.read("drama01")).thenReturn(changed);

		assertEquals(LinkResult.CANNOT_LINK, service.confirmLink(pending(), "passw0rd!"));
		verify(memberMapper, never()).linkSocial(any(), any(), any());
		verify(memberMapper, never()).markEmailVerified(any(), any());
	}

	@Test
	void wrongPasswordLinksNothing() {
		when(memberMapper.read("drama01")).thenReturn(member("drama01", "passw0rd!", null));

		assertEquals(LinkResult.WRONG_PASSWORD, service.confirmLink(pending(), "guess123!"));
		assertEquals(LinkResult.WRONG_PASSWORD, service.confirmLink(pending(), null));
		verify(memberMapper, never()).linkSocial(any(), any(), any());
	}

	@Test
	void memberWithoutPasswordCannotBeConfirmedThisWay() {
		when(memberMapper.read("drama01")).thenReturn(member("drama01", "anything1!", "kakao"));

		assertEquals(LinkResult.CANNOT_LINK, service.confirmLink(pending(), "anything1!"));
		verify(memberMapper, never()).linkSocial(any(), any(), any());
	}

	@Test
	void accountThatGotLinkedElsewhereMeanwhileIsNotLinkedAgain() {
		when(memberMapper.read("drama01")).thenReturn(member("drama01", "passw0rd!", null));
		when(memberMapper.findBySocial("google", "111")).thenReturn(member("someone", "x", null));

		assertEquals(LinkResult.CANNOT_LINK, service.confirmLink(pending(), "passw0rd!"));
		verify(memberMapper, never()).linkSocial(any(), any(), any());
	}

	@Test
	void unlinkRemovesTheLink() {
		when(memberMapper.findSocialProviders("drama01")).thenReturn(List.of("google"));
		when(memberMapper.read("drama01")).thenReturn(member("drama01", "passw0rd!", null));

		assertEquals(UnlinkResult.UNLINKED, service.unlink("drama01", "google"));
		verify(memberMapper).unlinkSocial("drama01", "google");
	}

	@Test
	void unlinkingSomethingNotLinkedDoesNothing() {
		assertEquals(UnlinkResult.NOT_LINKED, service.unlink("drama01", "kakao"));
		verify(memberMapper, never()).unlinkSocial(any(), any());
	}

	@Test
	void socialOnlyMemberKeepsTheLastLink() {
		//비밀번호가 없는 회원은 마지막 연결을 끊으면 로그인할 방법이 없다
		when(memberMapper.findSocialProviders("kakao_1")).thenReturn(List.of("kakao"));
		when(memberMapper.read("kakao_1")).thenReturn(member("kakao_1", "x", "kakao"));

		assertEquals(UnlinkResult.LAST_LOGIN_METHOD, service.unlink("kakao_1", "kakao"));
		verify(memberMapper, never()).unlinkSocial(any(), any());
	}

	@Test
	void socialOnlyMemberWithTwoLinksCanDropOne() {
		when(memberMapper.findSocialProviders("kakao_1")).thenReturn(List.of("kakao", "google"));
		when(memberMapper.read("kakao_1")).thenReturn(member("kakao_1", "x", "kakao"));

		assertEquals(UnlinkResult.UNLINKED, service.unlink("kakao_1", "kakao"));
		verify(memberMapper).unlinkSocial("kakao_1", "kakao");
	}
}
