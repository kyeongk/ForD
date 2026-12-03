package com.forD.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.forD.domain.AuthVO;
import com.forD.domain.MemberVO;
import com.forD.mail.MailService;
import com.forD.mapper.MemberAuthMapper;
import com.forD.mapper.MemberMapper;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

//이메일 중복 판단: 메일 인증을 쓰는 동안에는 인증을 마친 회원만 그 이메일의 주인으로 본다
class MemberServiceImplTests {

	private final MemberMapper mapper = mock(MemberMapper.class);
	private final MemberAuthMapper authMapper = mock(MemberAuthMapper.class);
	private final PasswordEncoder encoder = mock(PasswordEncoder.class);
	private final MailService mail = mock(MailService.class);
	private final MemberServiceImpl service = new MemberServiceImpl(mapper, authMapper, encoder, mail);

	private MemberVO member(String userid, String email) {
		MemberVO member = new MemberVO();
		member.setUserid(userid);
		member.setUserpw("passw0rd!");
		member.setUserEmail(email);
		return member;
	}

	@Test
	void withMailOnAnUnverifiedAccountDoesNotHoldTheEmail() {
		//누군가 인증 없이 이 이메일을 적어 둔 계정이 하나 있다
		when(mail.isEnabled()).thenReturn(true);
		when(mapper.emailDupliChk(any())).thenReturn(1);
		when(mapper.countVerifiedEmail("mine@example.com")).thenReturn(0);

		assertEquals(0, service.emailDupliChk(member("owner01", "mine@example.com")));

		//진짜 주인은 그 이메일로 가입할 수 있다
		service.signUp(member("owner01", "mine@example.com"));
		verify(mapper).signUp(any(MemberVO.class));
		verify(authMapper).signUp(any(AuthVO.class));
	}

	@Test
	void withMailOnAVerifiedAccountHoldsTheEmail() {
		when(mail.isEnabled()).thenReturn(true);
		when(mapper.countVerifiedEmail("taken@example.com")).thenReturn(1);

		assertEquals(1, service.emailDupliChk(member("late01", "taken@example.com")));

		service.signUp(member("late01", "taken@example.com"));
		verify(mapper, never()).signUp(any(MemberVO.class));
	}

	@Test
	void withMailOffAnyAccountHoldsTheEmail() {
		//인증할 방법이 없을 때는 예전처럼 같은 이메일이 하나라도 있으면 중복이다
		when(mail.isEnabled()).thenReturn(false);
		when(mapper.emailDupliChk(any())).thenReturn(1);

		assertEquals(1, service.emailDupliChk(member("late02", "taken@example.com")));

		service.signUp(member("late02", "taken@example.com"));
		verify(mapper, never()).signUp(any(MemberVO.class));
	}
}
