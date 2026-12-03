package com.forD.service;

import java.util.regex.Pattern;

import com.forD.domain.MemberVO;

//회원가입 입력값 검증. 화면(signUp.jsp)의 스크립트와 같은 규칙을 서버에서도 한 번 더 확인한다.
//화면 검증은 요청을 직접 보내면 건너뛸 수 있기 때문이다.
public final class SignUpValidator {
	//4~15자의 소문자와 숫자
	private static final Pattern ID=Pattern.compile("^[a-z0-9]{4,15}$");
	//8~16자, 소문자·숫자·특수문자를 모두 포함
	private static final Pattern PASSWORD=Pattern.compile("^(?=.*[a-z])(?=.*[0-9])(?=.*[#?!@$%^&\\-_]).{8,16}$");
	//1~10자의 한글, 영문, 숫자
	private static final Pattern NAME=Pattern.compile("^[가-힣A-Za-z0-9]{1,10}$");
	private static final Pattern EMAIL=Pattern.compile("^[0-9a-zA-Z]([-_.]?[0-9a-zA-Z])*@[0-9a-zA-Z]([-_.]?[0-9a-zA-Z])*\\.[a-zA-Z]{2,3}$");

	private SignUpValidator() {
	}

	//문제가 없으면 null, 있으면 사용자에게 보여줄 안내 문구
	public static String validate(MemberVO member) {
		if(!matches(ID, member.getUserid())) {
			return "아이디는 4~15자 사이의 소문자와 숫자로 입력해주세요.";
		}
		if(!matches(PASSWORD, member.getUserpw())) {
			return "비밀번호는 8~16자 사이의 소문자와 숫자, 특수문자를 모두 입력해주세요.";
		}
		if(!matches(EMAIL, member.getUserEmail())||member.getUserEmail().length()>100) {
			return "이메일 주소를 정확하게 입력해주세요.";
		}
		if(!matches(NAME, member.getUname())) {
			return "닉네임은 1~10자 사이의 한글, 영문, 숫자로 입력해주세요.";
		}
		return null;
	}

	//항목 하나만 따로 확인(인증번호 발송, 비밀번호 재설정에서 사용)
	public static boolean isValidEmail(String email) {
		return matches(EMAIL, email)&&email.length()<=100;
	}
	public static boolean isValidPassword(String password) {
		return matches(PASSWORD, password);
	}

	//닉네임 규칙만 따로 확인(회원정보 수정에서 사용)
	public static boolean isValidName(String name) {
		return matches(NAME, name);
	}

	private static boolean matches(Pattern pattern, String value) {
		return value!=null&&pattern.matcher(value).matches();
	}
}
