package com.forD.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Date;

import com.forD.domain.EmailCodeVO;
import com.forD.mail.EmailCodeService.CheckResult;
import com.forD.mail.EmailCodeService.SendResult;
import com.forD.mapper.EmailCodeMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class EmailCodeServiceTests {
	private static final String EMAIL = "me@example.com";

	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
	private EmailCodeMapper mapper;
	private MailService mailService;
	private EmailCodeService service;

	@BeforeEach
	void setUp() {
		mapper = mock(EmailCodeMapper.class);
		mailService = mock(MailService.class);
		when(mailService.isEnabled()).thenReturn(true);
		when(mailService.sendCode(anyString(), anyString(), anyString(), anyInt())).thenReturn(true);
		service = new EmailCodeService(mapper, mailService, passwordEncoder);
	}

	private EmailCodeVO saved(String code, long expiresInMillis, int failures, long sentMillisAgo) {
		EmailCodeVO vo = new EmailCodeVO();
		vo.setEmail(EMAIL);
		vo.setPurpose(EmailCodeService.SIGNUP);
		vo.setCodeHash(passwordEncoder.encode(code));
		vo.setExpiresAt(new Date(System.currentTimeMillis() + expiresInMillis));
		vo.setFailures(failures);
		vo.setSentAt(new Date(System.currentTimeMillis() - sentMillisAgo));
		return vo;
	}

	@Test
	void sendsASixDigitCodeAndStoresOnlyItsHash() {
		assertEquals(SendResult.SENT, service.send(EMAIL, EmailCodeService.SIGNUP));

		ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
		verify(mailService).sendCode(eq(EMAIL), eq("회원가입"), code.capture(), eq(EmailCodeService.VALID_MINUTES));
		assertTrue(code.getValue().matches("\\d{6}"));

		ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
		ArgumentCaptor<Date> expiresAt = ArgumentCaptor.forClass(Date.class);
		verify(mapper).save(eq(EMAIL), eq(EmailCodeService.SIGNUP), hash.capture(), expiresAt.capture(), any());
		assertNotEquals(code.getValue(), hash.getValue());
		assertTrue(passwordEncoder.matches(code.getValue(), hash.getValue()));
		long validFor = expiresAt.getValue().getTime() - System.currentTimeMillis();
		assertTrue(validFor > 9 * 60_000L && validFor <= 10 * 60_000L);
	}

	@Test
	void doesNotResendWithinAMinute() {
		when(mapper.find(EMAIL, EmailCodeService.SIGNUP)).thenReturn(saved("123456", 600_000, 0, 30_000));

		assertEquals(SendResult.TOO_SOON, service.send(EMAIL, EmailCodeService.SIGNUP));
		verify(mailService, never()).sendCode(anyString(), anyString(), anyString(), anyInt());
	}

	@Test
	void resendsAfterAMinute() {
		when(mapper.find(EMAIL, EmailCodeService.SIGNUP)).thenReturn(saved("123456", 600_000, 0, 61_000));

		assertEquals(SendResult.SENT, service.send(EMAIL, EmailCodeService.SIGNUP));
	}

	@Test
	void doesNothingWhenMailIsOff() {
		when(mailService.isEnabled()).thenReturn(false);

		assertEquals(SendResult.MAIL_OFF, service.send(EMAIL, EmailCodeService.SIGNUP));
		verify(mapper, never()).save(any(), any(), any(), any(), any());
	}

	@Test
	void failedDeliveryLeavesNoCodeBehind() {
		when(mailService.sendCode(anyString(), anyString(), anyString(), anyInt())).thenReturn(false);

		assertEquals(SendResult.FAILED, service.send(EMAIL, EmailCodeService.SIGNUP));
		verify(mapper).remove(EMAIL, EmailCodeService.SIGNUP);
	}

	@Test
	void correctCodePassesOnceAndIsRemoved() {
		when(mapper.find(EMAIL, EmailCodeService.SIGNUP)).thenReturn(saved("123456", 600_000, 0, 0));

		assertEquals(CheckResult.OK, service.check(EMAIL, EmailCodeService.SIGNUP, " 123456 "));
		verify(mapper).remove(EMAIL, EmailCodeService.SIGNUP);
	}

	@Test
	void wrongCodeCountsAsAFailure() {
		when(mapper.find(EMAIL, EmailCodeService.SIGNUP)).thenReturn(saved("123456", 600_000, 0, 0));

		assertEquals(CheckResult.WRONG, service.check(EMAIL, EmailCodeService.SIGNUP, "000000"));
		assertEquals(CheckResult.WRONG, service.check(EMAIL, EmailCodeService.SIGNUP, null));
		verify(mapper, org.mockito.Mockito.times(2)).addFailure(EMAIL, EmailCodeService.SIGNUP);
		verify(mapper, never()).remove(any(), any());
	}

	@Test
	void expiredOrMissingCodeIsRejectedEvenIfItMatches() {
		when(mapper.find(EMAIL, EmailCodeService.SIGNUP)).thenReturn(saved("123456", -1_000, 0, 0));
		assertEquals(CheckResult.EXPIRED, service.check(EMAIL, EmailCodeService.SIGNUP, "123456"));

		when(mapper.find(EMAIL, EmailCodeService.SIGNUP)).thenReturn(null);
		assertEquals(CheckResult.EXPIRED, service.check(EMAIL, EmailCodeService.SIGNUP, "123456"));
	}

	@Test
	void codeIsDeadAfterFiveWrongGuesses() {
		when(mapper.find(EMAIL, EmailCodeService.SIGNUP)).thenReturn(saved("123456", 600_000, EmailCodeService.MAX_FAILURES, 0));

		assertEquals(CheckResult.EXPIRED, service.check(EMAIL, EmailCodeService.SIGNUP, "123456"));
	}

	@Test
	void codeForOnePurposeDoesNotWorkForAnother() {
		//가입용으로 받은 번호로 비밀번호를 재설정할 수 없다
		when(mapper.find(EMAIL, EmailCodeService.SIGNUP)).thenReturn(saved("123456", 600_000, 0, 0));

		assertEquals(CheckResult.EXPIRED, service.check(EMAIL, EmailCodeService.RESET, "123456"));
	}

	@Test
	void limiterAllowsTenRequestsAnHourPerSource() {
		SendLimiter limiter = new SendLimiter();
		long now = 1_000_000L;
		for (int i = 0; i < SendLimiter.MAX_PER_WINDOW; i++) {
			assertTrue(limiter.allow("1.2.3.4", now + i));
		}
		assertFalse(limiter.allow("1.2.3.4", now + 100));
		//다른 곳에서 온 요청은 영향받지 않는다
		assertTrue(limiter.allow("5.6.7.8", now + 100));
		//한 시간이 지나면 다시 허용된다
		assertTrue(limiter.allow("1.2.3.4", now + SendLimiter.WINDOW_MILLIS + 50));
	}
}
