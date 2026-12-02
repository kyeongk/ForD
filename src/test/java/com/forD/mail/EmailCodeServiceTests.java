package com.forD.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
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
import org.mockito.InOrder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class EmailCodeServiceTests {
	private static final String EMAIL = "me@example.com";
	private static final String SIGNUP = EmailCodeService.SIGNUP;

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
		when(mapper.insertIfAbsent(anyString(), anyString(), anyString(), any(), any())).thenReturn(1);
		//기본 상태: 저장된 번호가 없다(바꿀 줄이 없으니 0, 새로 넣는 것은 성공)
		when(mapper.replaceIfOlderThan(anyString(), anyString(), anyString(), any(), any(), any())).thenReturn(0);
		service = new EmailCodeService(mapper, mailService, passwordEncoder);
	}

	private EmailCodeVO saved(String code, int attempts, long sentMillisAgo) {
		EmailCodeVO vo = new EmailCodeVO();
		vo.setEmail(EMAIL);
		vo.setPurpose(SIGNUP);
		vo.setCodeHash(passwordEncoder.encode(code));
		vo.setExpiresAt(new Date(System.currentTimeMillis() + 600_000));
		vo.setFailures(attempts);
		vo.setSentAt(new Date(System.currentTimeMillis() - sentMillisAgo));
		return vo;
	}

	//DB 가 "시도해도 된다"고 답하는 상태(횟수가 남아 있고 만료 전)
	private void attemptAllowed() {
		when(mapper.claimAttempt(eq(EMAIL), eq(SIGNUP), eq(EmailCodeService.MAX_ATTEMPTS), any())).thenReturn(1);
	}

	// ---------- 발송 ----------

	@Test
	void sendsAnEightDigitCodeAndStoresOnlyItsHash() {
		assertEquals(SendResult.SENT, service.send(EMAIL, SIGNUP));

		ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
		verify(mailService).sendCode(eq(EMAIL), eq("회원가입"), code.capture(), eq(EmailCodeService.VALID_MINUTES));
		assertTrue(code.getValue().matches("\\d{8}"));

		ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
		ArgumentCaptor<Date> expiresAt = ArgumentCaptor.forClass(Date.class);
		verify(mapper).insertIfAbsent(eq(EMAIL), eq(SIGNUP), hash.capture(), expiresAt.capture(), any());
		assertNotEquals(code.getValue(), hash.getValue());
		assertTrue(passwordEncoder.matches(code.getValue(), hash.getValue()));
		long validFor = expiresAt.getValue().getTime() - System.currentTimeMillis();
		assertTrue(validFor > 9 * 60_000L && validFor <= 10 * 60_000L);
	}

	@Test
	void simultaneousRequestsCannotSkipTheResendInterval() {
		//두 요청이 동시에 "보낸 지 1분이 지났다"고 판단했더라도, DB 의 조건부 저장에 성공한 쪽만 보낸다.
		//저장에 실패한 쪽(이미 다른 요청이 방금 저장함)은 메일도 보내지 않는다
		when(mapper.find(EMAIL, SIGNUP)).thenReturn(saved("12345678", 2, 61_000));
		when(mapper.replaceIfOlderThan(anyString(), anyString(), anyString(), any(), any(), any())).thenReturn(0);
		when(mapper.insertIfAbsent(anyString(), anyString(), anyString(), any(), any())).thenReturn(0);

		assertEquals(SendResult.TOO_SOON, service.send(EMAIL, SIGNUP));
		verify(mailService, never()).sendCode(anyString(), anyString(), anyString(), anyInt());
	}

	@Test
	void resendIsOnlyAllowedAMinuteAfterTheLastOne() {
		when(mapper.find(EMAIL, SIGNUP)).thenReturn(saved("12345678", 0, 61_000));
		when(mapper.replaceIfOlderThan(anyString(), anyString(), anyString(), any(), any(), any())).thenReturn(1);

		service.send(EMAIL, SIGNUP);

		//"이 시각 이전에 보낸 번호만 바꿔도 된다"는 기준이 정확히 1분 전이다
		ArgumentCaptor<Date> sentAt = ArgumentCaptor.forClass(Date.class);
		ArgumentCaptor<Date> resendAfter = ArgumentCaptor.forClass(Date.class);
		verify(mapper).replaceIfOlderThan(eq(EMAIL), eq(SIGNUP), anyString(), any(), sentAt.capture(), resendAfter.capture());
		assertEquals(EmailCodeService.RESEND_SECONDS * 1000L, sentAt.getValue().getTime() - resendAfter.getValue().getTime());
	}

	@Test
	void doesNotResendWithinAMinute() {
		when(mapper.find(EMAIL, SIGNUP)).thenReturn(saved("12345678", 0, 30_000));

		assertEquals(SendResult.TOO_SOON, service.send(EMAIL, SIGNUP));
		verify(mailService, never()).sendCode(anyString(), anyString(), anyString(), anyInt());
	}

	@Test
	void resendsAfterAMinuteWithAFreshCode() {
		when(mapper.find(EMAIL, SIGNUP)).thenReturn(saved("12345678", 3, 61_000));
		when(mapper.replaceIfOlderThan(anyString(), anyString(), anyString(), any(), any(), any())).thenReturn(1);

		assertEquals(SendResult.SENT, service.send(EMAIL, SIGNUP));
		verify(mapper).replaceIfOlderThan(eq(EMAIL), eq(SIGNUP), anyString(), any(), any(), any());
	}

	@Test
	void usedUpAttemptsDoNotLockTheAddress() {
		//남이 일부러 틀려서 주인의 가입이나 비밀번호 찾기를 막을 수 없도록, 시도를 다 써도 새 번호는 받을 수 있다
		when(mapper.find(EMAIL, SIGNUP)).thenReturn(saved("12345678", EmailCodeService.MAX_ATTEMPTS, 61_000));
		when(mapper.replaceIfOlderThan(anyString(), anyString(), anyString(), any(), any(), any())).thenReturn(1);

		assertEquals(SendResult.SENT, service.send(EMAIL, SIGNUP));
	}

	@Test
	void codesAreEightRandomDigits() {
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (int i = 0; i < 200; i++) {
			String code = EmailCodeService.newCode();
			assertTrue(code.matches("\\d{8}"), code);
			seen.add(code);
		}
		assertTrue(seen.size() > 190);
	}

	@Test
	void doesNothingWhenMailIsOff() {
		when(mailService.isEnabled()).thenReturn(false);

		assertEquals(SendResult.MAIL_OFF, service.send(EMAIL, SIGNUP));
		verify(mapper, never()).insertIfAbsent(any(), any(), any(), any(), any());
	}

	@Test
	void failedDeliveryLeavesNoCodeBehind() {
		when(mailService.sendCode(anyString(), anyString(), anyString(), anyInt())).thenReturn(false);

		assertEquals(SendResult.FAILED, service.send(EMAIL, SIGNUP));
		verify(mapper).consume(eq(EMAIL), eq(SIGNUP), anyString());
	}

	// ---------- 확인 ----------

	@Test
	void correctCodePassesAndIsConsumed() {
		attemptAllowed();
		EmailCodeVO code = saved("12345678", 1, 0);
		when(mapper.find(EMAIL, SIGNUP)).thenReturn(code);
		when(mapper.consume(EMAIL, SIGNUP, code.getCodeHash())).thenReturn(1);

		assertEquals(CheckResult.OK, service.check(EMAIL, SIGNUP, " 12345678 "));
	}

	@Test
	void attemptIsRecordedBeforeTheCodeIsCompared() {
		//횟수를 먼저 차감하고 비교해야, 동시에 여러 요청을 보내도 제한을 넘겨 시도할 수 없다
		attemptAllowed();
		when(mapper.find(EMAIL, SIGNUP)).thenReturn(saved("12345678", 1, 0));

		assertEquals(CheckResult.WRONG, service.check(EMAIL, SIGNUP, "00000000"));

		InOrder order = inOrder(mapper);
		order.verify(mapper).claimAttempt(eq(EMAIL), eq(SIGNUP), eq(EmailCodeService.MAX_ATTEMPTS), any());
		order.verify(mapper).find(EMAIL, SIGNUP);
		verify(mapper, never()).consume(any(), any(), any());
	}

	@Test
	void noAttemptLeftOrExpiredMeansTheCodeIsNeverCompared() {
		//DB 가 시도를 받아 주지 않으면(횟수 초과, 만료, 없는 번호) 맞는 번호를 넣어도 통과하지 못한다
		when(mapper.claimAttempt(any(), any(), anyInt(), any())).thenReturn(0);
		when(mapper.find(EMAIL, SIGNUP)).thenReturn(saved("12345678", EmailCodeService.MAX_ATTEMPTS, 0));

		assertEquals(CheckResult.EXPIRED, service.check(EMAIL, SIGNUP, "12345678"));
		verify(mapper, never()).find(any(), any());
		verify(mapper, never()).consume(any(), any(), any());
	}

	@Test
	void codeAlreadyConsumedByAnotherRequestFails() {
		//같은 번호로 두 요청이 동시에 들어오면 먼저 지운 쪽만 성공한다
		attemptAllowed();
		EmailCodeVO code = saved("12345678", 1, 0);
		when(mapper.find(EMAIL, SIGNUP)).thenReturn(code);
		when(mapper.consume(EMAIL, SIGNUP, code.getCodeHash())).thenReturn(0);

		assertEquals(CheckResult.EXPIRED, service.check(EMAIL, SIGNUP, "12345678"));
	}

	@Test
	void missingCodeIsWrongNotACrash() {
		attemptAllowed();
		when(mapper.find(EMAIL, SIGNUP)).thenReturn(saved("12345678", 1, 0));

		assertEquals(CheckResult.WRONG, service.check(EMAIL, SIGNUP, null));
	}

	@Test
	void codeForOnePurposeDoesNotWorkForAnother() {
		//가입용으로 받은 번호로 비밀번호를 재설정할 수 없다(용도별로 따로 저장된다)
		attemptAllowed();
		when(mapper.find(EMAIL, SIGNUP)).thenReturn(saved("12345678", 1, 0));

		assertEquals(CheckResult.EXPIRED, service.check(EMAIL, EmailCodeService.RESET, "12345678"));
	}

	// ---------- 요청 횟수 제한 ----------

	@Test
	void limiterAllowsALimitedNumberPerHourPerSource() {
		SendLimiter limiter = new SendLimiter();
		long now = 1_000_000L;
		for (int i = 0; i < 10; i++) {
			assertTrue(limiter.allow("send:1.2.3.4", 10, now + i));
		}
		assertFalse(limiter.allow("send:1.2.3.4", 10, now + 100));
		//다른 곳에서 온 요청, 다른 종류의 요청은 영향받지 않는다
		assertTrue(limiter.allow("send:5.6.7.8", 10, now + 100));
		assertTrue(limiter.allow("check:1.2.3.4", 30, now + 100));
		//한 시간이 지나면 다시 허용된다
		assertTrue(limiter.allow("send:1.2.3.4", 10, now + SendLimiter.WINDOW_MILLIS + 50));
	}
}
