package com.forD.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import lombok.extern.log4j.Log4j2;

//메일 발송. 메일 계정(MAIL_USERNAME, MAIL_PASSWORD)을 넣었을 때만 켜진다.
//꺼져 있으면 이메일 인증과 비밀번호 찾기 없이 예전처럼 동작한다.
@Log4j2
@Service
public class MailService {
	private final JavaMailSender mailSender;
	private final String from;
	private final boolean enabled;

	public MailService(JavaMailSender mailSender,
			@Value("${spring.mail.username:}") String username,
			@Value("${spring.mail.password:}") String password,
			@Value("${ford.mail.from:}") String from) {
		this.mailSender=mailSender;
		this.enabled=StringUtils.hasText(username)&&StringUtils.hasText(password);
		this.from=StringUtils.hasText(from)?from:username;
	}

	public boolean isEnabled() {
		return enabled;
	}

	//인증번호 메일. 보내지 못하면 false
	public boolean sendCode(String to, String purposeLabel, String code, int validMinutes) {
		return send(to, "[For D] "+purposeLabel+" 인증번호",
				"For D "+purposeLabel+" 인증번호입니다.\n\n"
				+"    "+code+"\n\n"
				+validMinutes+"분 안에 화면에 입력해주세요.\n"
				+"본인이 요청하지 않았다면 이 메일은 무시하셔도 됩니다.");
	}

	//소셜 계정이 연결됐다는 알림. 본인이 한 일이 아니면 알아챌 수 있게 한다
	public boolean sendSocialLinkedNotice(String to, String userid, String providerLabel) {
		return send(to, "[For D] "+providerLabel+" 계정이 연결되었습니다",
				userid+" 계정에 "+providerLabel+" 계정이 연결되었습니다.\n"
				+"이제 "+providerLabel+" 버튼으로 이 계정에 로그인할 수 있습니다.\n\n"
				+"본인이 연결한 것이 아니라면, 로그인한 뒤 마이페이지에서 연결을 해제하고 비밀번호를 변경해주세요.");
	}

	private boolean send(String to, String subject, String text) {
		if(!enabled||!StringUtils.hasText(to)) {
			return false;
		}
		try {
			SimpleMailMessage message=new SimpleMailMessage();
			message.setFrom(from);
			message.setTo(to);
			message.setSubject(subject);
			message.setText(text);
			mailSender.send(message);
			return true;
		}catch(MailException e) {
			//받는 주소나 본문은 남기지 않고 원인만 기록한다
			log.error("메일 발송 실패: "+e.getMessage());
			return false;
		}
	}
}
