package com.forD.controller;

import java.security.Principal;

import com.forD.domain.MemberVO;
import com.forD.mail.EmailCodeService;
import com.forD.mail.EmailCodeService.CheckResult;
import com.forD.mail.EmailCodeService.SendResult;
import com.forD.mail.MailService;
import com.forD.mail.SendLimiter;
import com.forD.mapper.MemberMapper;
import com.forD.service.MemberService;
import com.forD.service.SignUpValidator;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.AllArgsConstructor;

//이메일 인증번호를 쓰는 기능 세 가지
// (1) 회원가입: 입력한 이메일이 본인 것인지 확인
// (2) 마이페이지: 이미 가입한 회원이 자기 이메일을 인증
// (3) 비밀번호 찾기: 이메일로 본인 확인 후 새 비밀번호 설정
//화면의 스크립트가 호출하고, 결과는 짧은 문자열로 돌려준다.
@Controller
@AllArgsConstructor
public class EmailController {
	//가입 화면에서 인증을 마친 이메일을 세션에 적어 두는 이름. 가입 처리(MemberController)가 확인한다
	public static final String VERIFIED_SIGNUP_EMAIL="ford.email.verifiedForSignUp";

	private EmailCodeService emailCodes;
	private MailService mailService;
	private SendLimiter limiter;
	private MemberMapper memberMapper;
	private MemberService memberService;
	private PasswordEncoder passwordEncoder;
	private PersistentTokenRepository rememberMeTokens;

	private static String sendResult(SendResult result) {
		return switch(result) {
			case SENT -> "sent";
			case TOO_SOON -> "wait";
			case MAIL_OFF -> "off";
			case FAILED -> "fail";
		};
	}
	private static String checkResult(CheckResult result) {
		return switch(result) {
			case OK -> "ok";
			case WRONG -> "wrong";
			case EXPIRED -> "expired";
		};
	}

	//-------- (1) 회원가입 --------

	@ResponseBody
	@PostMapping("/member/email/send")
	public String sendForSignUp(@RequestParam("userEmail") String userEmail, HttpServletRequest request) {
		if(!SignUpValidator.isValidEmail(userEmail)) {
			return "invalid";
		}
		if(!limiter.allowSend(request.getRemoteAddr())) {
			return "limit";
		}
		MemberVO probe=new MemberVO();
		probe.setUserEmail(userEmail);
		if(memberService.emailDupliChk(probe)>0) {
			return "exists";
		}
		return sendResult(emailCodes.send(userEmail, EmailCodeService.SIGNUP));
	}

	@ResponseBody
	@PostMapping("/member/email/check")
	public String checkForSignUp(@RequestParam("userEmail") String userEmail, @RequestParam("code") String code,
			HttpSession session, HttpServletRequest request) {
		if(!limiter.allowCheck(request.getRemoteAddr())) {
			return "limit";
		}
		CheckResult result=emailCodes.check(userEmail, EmailCodeService.SIGNUP, code);
		if(result==CheckResult.OK) {
			session.setAttribute(VERIFIED_SIGNUP_EMAIL, userEmail);
		}
		return checkResult(result);
	}

	//-------- (2) 마이페이지에서 내 이메일 인증 --------

	@ResponseBody
	@PostMapping("/member/email/sendMine")
	@PreAuthorize("isAuthenticated()")
	public String sendForMine(Principal principal, HttpServletRequest request) {
		MemberVO member=memberMapper.read(principal.getName());
		if(member.getUserEmail()==null||member.isEmailVerified()) {
			return "invalid";
		}
		if(!limiter.allowSend(request.getRemoteAddr())) {
			return "limit";
		}
		return sendResult(emailCodes.send(member.getUserEmail(), EmailCodeService.VERIFY));
	}

	@ResponseBody
	@PostMapping("/member/email/checkMine")
	@PreAuthorize("isAuthenticated()")
	public String checkForMine(@RequestParam("code") String code, Principal principal, HttpServletRequest request) {
		if(!limiter.allowCheck(request.getRemoteAddr())) {
			return "limit";
		}
		MemberVO member=memberMapper.read(principal.getName());
		if(member.getUserEmail()==null) {
			return "expired";
		}
		String email=member.getUserEmail();
		CheckResult result=emailCodes.check(email, EmailCodeService.VERIFY, code);
		//인증번호를 받은 그 이메일이 지금도 회원의 이메일일 때만 인증 표시를 한다(확인하는 사이에 이메일을 바꿨다면 표시되지 않는다)
		if(result==CheckResult.OK&&memberMapper.markEmailVerified(member.getUserid(), email)!=1) {
			return "expired";
		}
		return checkResult(result);
	}

	//-------- (3) 비밀번호 찾기 --------

	@GetMapping("/member/findPw")
	public String findPwForm() {
		return mailService.isEnabled()?"member/findPw":"redirect:/customLogin";
	}

	//아이디와 이메일이 맞는 회원에게만 실제로 보내지만, 맞든 틀리든 같은 응답을 준다.
	//응답이 다르면 "이 아이디가 이 이메일로 가입했는지"를 알아내는 데 쓸 수 있기 때문이다.
	@ResponseBody
	@PostMapping("/member/findPw/send")
	public String sendForReset(@RequestParam("userid") String userid, @RequestParam("userEmail") String userEmail, HttpServletRequest request) {
		if(!mailService.isEnabled()) {
			return "off";
		}
		if(!limiter.allowSend(request.getRemoteAddr())) {
			return "limit";
		}
		MemberVO member=resettableMember(userid, userEmail);
		if(member!=null) {
			emailCodes.send(member.getUserEmail(), EmailCodeService.RESET);
		}
		return "sent";
	}

	//실패는 이유를 구분하지 않고 "fail" 하나로 답한다.
	//"없는 회원"과 "인증번호가 틀림"을 다르게 답하면, 위에서 숨긴 가입 여부를 여기서 알아낼 수 있기 때문이다.
	@ResponseBody
	@PostMapping("/member/findPw/reset")
	public String resetPassword(@RequestParam("userid") String userid, @RequestParam("userEmail") String userEmail,
			@RequestParam("code") String code, @RequestParam("userpw") String userpw, HttpServletRequest request) {
		if(!SignUpValidator.isValidPassword(userpw)) {
			return "invalid";
		}
		if(!limiter.allowCheck(request.getRemoteAddr())) {
			return "limit";
		}
		MemberVO member=resettableMember(userid, userEmail);
		if(member==null||emailCodes.check(member.getUserEmail(), EmailCodeService.RESET, code)!=CheckResult.OK) {
			return "fail";
		}
		member.setUserpw(passwordEncoder.encode(userpw));
		memberMapper.modifyPwByUser(member);
		//메일로 받은 번호를 맞혔으니 그 이메일도 본인 것으로 확인된 셈이다
		memberMapper.markEmailVerified(member.getUserid(), member.getUserEmail());
		//비밀번호를 잊었거나 뺏겼을 수 있으므로 "로그인 유지"로 남아 있던 다른 기기의 로그인도 끊는다
		rememberMeTokens.removeUserTokens(member.getUserid());
		return "ok";
	}

	//비밀번호를 재설정할 수 있는 회원: 아이디와 이메일이 맞고, 비밀번호로 로그인하는 회원(소셜로만 가입한 회원 제외)
	private MemberVO resettableMember(String userid, String userEmail) {
		MemberVO member=memberMapper.read(userid);
		if(member==null||member.isSocial()||member.getUserEmail()==null||!member.getUserEmail().equalsIgnoreCase(userEmail.trim())) {
			return null;
		}
		return member;
	}
}
