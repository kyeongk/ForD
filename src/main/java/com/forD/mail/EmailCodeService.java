package com.forD.mail;

import java.security.SecureRandom;
import java.util.Date;

import com.forD.domain.EmailCodeVO;
import com.forD.mapper.EmailCodeMapper;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import lombok.AllArgsConstructor;

//이메일 인증번호 발급과 확인.
// - 6자리 숫자, 10분 유효, 5번 틀리면 다시 받아야 한다
// - 같은 주소로는 1분에 한 번만 보낸다
// - 인증번호는 해시로만 저장한다
@Service
@AllArgsConstructor
public class EmailCodeService {
	//용도. 용도가 다르면 인증번호도 따로 관리된다(가입용 번호로 비밀번호를 바꿀 수 없다)
	public static final String SIGNUP="signup";
	public static final String VERIFY="verify";
	public static final String RESET="reset";

	public static final int VALID_MINUTES=10;
	public static final int MAX_FAILURES=5;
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
		String code=String.format("%06d", RANDOM.nextInt(1_000_000));
		//보내기 전에 저장해 둔다. 발송이 실패하면 지워서 바로 다시 시도할 수 있게 한다
		mapper.save(email, purpose, passwordEncoder.encode(code), new Date(now.getTime()+VALID_MINUTES*60_000L), now);
		if(!mailService.sendCode(email, label(purpose), code, VALID_MINUTES)) {
			mapper.remove(email, purpose);
			return SendResult.FAILED;
		}
		return SendResult.SENT;
	}

	//맞으면 인증번호를 지워서 한 번만 쓸 수 있게 한다
	public CheckResult check(String email, String purpose, String code) {
		EmailCodeVO saved=mapper.find(email, purpose);
		if(saved==null||saved.getExpiresAt().before(new Date())||saved.getFailures()>=MAX_FAILURES) {
			return CheckResult.EXPIRED;
		}
		if(code==null||!passwordEncoder.matches(code.trim(), saved.getCodeHash())) {
			mapper.addFailure(email, purpose);
			return CheckResult.WRONG;
		}
		mapper.remove(email, purpose);
		return CheckResult.OK;
	}

	private static String label(String purpose) {
		return switch(purpose) {
			case SIGNUP -> "회원가입";
			case RESET -> "비밀번호 재설정";
			default -> "이메일";
		};
	}
}
