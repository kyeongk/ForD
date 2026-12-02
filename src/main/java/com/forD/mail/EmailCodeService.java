package com.forD.mail;

import java.security.SecureRandom;
import java.util.Date;

import com.forD.domain.EmailCodeVO;
import com.forD.mapper.EmailCodeMapper;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import lombok.AllArgsConstructor;

//이메일 인증번호 발급과 확인.
// - 6자리 숫자, 10분 유효, 한 번만 쓸 수 있다
// - 5번까지만 시도할 수 있다. 다시 받아도 30분 안에는 횟수가 이어지고, 다 쓰면 30분 동안 새 번호도 받을 수 없다
//   (6자리 숫자는 경우의 수가 적어서, 시도 횟수를 묶어 두지 않으면 계속 받아 가며 맞힐 수 있다)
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
	public static final int MAX_ATTEMPTS=5;
	public static final int RESEND_SECONDS=60;
	public static final int LOCK_MINUTES=30;

	public enum SendResult { SENT, TOO_SOON, LOCKED, MAIL_OFF, FAILED }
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
		Date lockWindowStart=new Date(now.getTime()-LOCK_MINUTES*60_000L);
		EmailCodeVO last=mapper.find(email, purpose);
		if(last!=null) {
			if(now.getTime()-last.getSentAt().getTime()<RESEND_SECONDS*1000L) {
				return SendResult.TOO_SOON;
			}
			//시도 횟수를 다 썼으면 잠시 새 번호도 주지 않는다
			if(last.getFailures()>=MAX_ATTEMPTS&&last.getSentAt().after(lockWindowStart)) {
				return SendResult.LOCKED;
			}
		}
		String code=String.format("%06d", RANDOM.nextInt(1_000_000));
		//보내기 전에 저장해 둔다. 발송이 실패했고 이전 기록이 없었다면 지워서 바로 다시 시도할 수 있게 한다
		mapper.save(email, purpose, passwordEncoder.encode(code), new Date(now.getTime()+VALID_MINUTES*60_000L), now, lockWindowStart);
		if(!mailService.sendCode(email, label(purpose), code, VALID_MINUTES)) {
			if(last==null) {
				mapper.remove(email, purpose);
			}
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

	private static String label(String purpose) {
		return switch(purpose) {
			case SIGNUP -> "회원가입";
			case RESET -> "비밀번호 재설정";
			default -> "이메일";
		};
	}
}
