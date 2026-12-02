package com.forD.mail;

import java.security.SecureRandom;
import java.util.Date;

import com.forD.domain.EmailCodeVO;
import com.forD.mapper.EmailCodeMapper;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import lombok.AllArgsConstructor;

//이메일 인증번호 발급과 확인.
// - 8자리 숫자, 10분 유효, 한 번만 쓸 수 있다
// - 번호 하나에 5번까지만 시도할 수 있고, 같은 주소로는 1분에 한 번만 보낸다
// - 인증번호는 해시로만 저장한다
//
//맞혀 보기(무차별 대입)를 막는 방법으로 "여러 번 틀리면 그 이메일을 한동안 잠그기"는 쓰지 않는다.
//잠금은 남이 일부러 틀려서 주인의 가입이나 비밀번호 찾기를 막는 데 쓰일 수 있기 때문이다.
//대신 번호를 8자리로 길게 해서, 한 주소에 대해 시도할 수 있는 속도(1분에 5번)로는 사실상 맞힐 수 없게 한다.
//  1억 가지 / 하루 최대 7,200번  ->  평균 19년
@Service
@AllArgsConstructor
public class EmailCodeService {
	//용도. 용도가 다르면 인증번호도 따로 관리된다(가입용 번호로 비밀번호를 바꿀 수 없다)
	public static final String SIGNUP="signup";
	public static final String VERIFY="verify";
	public static final String RESET="reset";

	public static final int CODE_LENGTH=8;
	public static final int VALID_MINUTES=10;
	public static final int MAX_ATTEMPTS=5;
	public static final int RESEND_SECONDS=60;

	public enum SendResult { SENT, TOO_SOON, MAIL_OFF, FAILED }
	public enum CheckResult { OK, WRONG, EXPIRED }

	private static final SecureRandom RANDOM=new SecureRandom();

	private EmailCodeMapper mapper;
	private MailService mailService;
	private PasswordEncoder passwordEncoder;

	public SendResult send(String email, String purpose) {
		if(!mailService.isEnabled()) {
			return SendResult.MAIL_OFF;
		}
		Date now=new Date();
		EmailCodeVO last=mapper.find(email, purpose);
		if(last!=null&&now.getTime()-last.getSentAt().getTime()<RESEND_SECONDS*1000L) {
			return SendResult.TOO_SOON;
		}
		String code=newCode();
		//보내기 전에 저장해 둔다. 발송이 실패하면 방금 저장한 번호를 지워서 바로 다시 시도할 수 있게 한다
		String codeHash=passwordEncoder.encode(code);
		Date expiresAt=new Date(now.getTime()+VALID_MINUTES*60_000L);
		Date resendAfter=new Date(now.getTime()-RESEND_SECONDS*1000L);
		//위의 간격 확인은 빠르게 돌려보내기 위한 것이고, 실제 판정은 DB 의 조건부 저장이 한다.
		//동시에 들어온 요청 중 하나만 저장에 성공하므로, 한 주소에 대해 1분에 번호 하나(= 시도 5번)를 넘길 수 없다
		boolean stored=mapper.replaceIfOlderThan(email, purpose, codeHash, expiresAt, now, resendAfter)==1
				||mapper.insertIfAbsent(email, purpose, codeHash, expiresAt, now)==1;
		if(!stored) {
			return SendResult.TOO_SOON;
		}
		if(!mailService.sendCode(email, label(purpose), code, VALID_MINUTES)) {
			mapper.consume(email, purpose, codeHash);
			return SendResult.FAILED;
		}
		return SendResult.SENT;
	}

	public CheckResult check(String email, String purpose, String code) {
		//비교하기 전에 시도 한 번을 먼저 기록한다(횟수가 남아 있고 만료 전일 때만 기록된다).
		//"횟수 확인 -> 비교 -> 횟수 증가" 순서로 하면 요청을 동시에 여러 개 보내 제한을 넘길 수 있다
		if(mapper.claimAttempt(email, purpose, MAX_ATTEMPTS, new Date())!=1) {
			return CheckResult.EXPIRED;
		}
		EmailCodeVO saved=mapper.find(email, purpose);
		if(saved==null) {
			return CheckResult.EXPIRED;
		}
		if(code==null||!passwordEncoder.matches(code.trim(), saved.getCodeHash())) {
			return CheckResult.WRONG;
		}
		//맞혔으면 지워서 한 번만 쓸 수 있게 한다. 동시에 들어온 다른 요청이 먼저 썼다면 실패로 본다
		return mapper.consume(email, purpose, saved.getCodeHash())==1?CheckResult.OK:CheckResult.EXPIRED;
	}

	//CODE_LENGTH 자리 숫자(앞자리가 0일 수 있다)
	static String newCode() {
		StringBuilder code=new StringBuilder(CODE_LENGTH);
		for(int i=0;i<CODE_LENGTH;i++) {
			code.append(RANDOM.nextInt(10));
		}
		return code.toString();
	}

	private static String label(String purpose) {
		return switch(purpose) {
			case SIGNUP -> "회원가입";
			case RESET -> "비밀번호 재설정";
			default -> "이메일";
		};
	}
}
