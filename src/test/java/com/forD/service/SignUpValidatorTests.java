package com.forD.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.forD.domain.MemberVO;

import org.junit.jupiter.api.Test;

class SignUpValidatorTests {

	private MemberVO member(String userid, String userpw, String email, String uname) {
		MemberVO vo = new MemberVO();
		vo.setUserid(userid);
		vo.setUserpw(userpw);
		vo.setUserEmail(email);
		vo.setUname(uname);
		return vo;
	}

	@Test
	void acceptsValidInput() {
		assertNull(SignUpValidator.validate(member("drama01", "passw0rd!", "drama01@example.com", "드라마팬1")));
	}

	@Test
	void rejectsBadUserid() {
		assertNotNull(SignUpValidator.validate(member("abc", "passw0rd!", "a@example.com", "name")));
		assertNotNull(SignUpValidator.validate(member("Drama01", "passw0rd!", "a@example.com", "name")));
		assertNotNull(SignUpValidator.validate(member("drama 01", "passw0rd!", "a@example.com", "name")));
		assertNotNull(SignUpValidator.validate(member(null, "passw0rd!", "a@example.com", "name")));
	}

	@Test
	void rejectsWeakPassword() {
		assertNotNull(SignUpValidator.validate(member("drama01", "short1!", "a@example.com", "name")));
		assertNotNull(SignUpValidator.validate(member("drama01", "password1", "a@example.com", "name")));
		assertNotNull(SignUpValidator.validate(member("drama01", "password!", "a@example.com", "name")));
		assertNotNull(SignUpValidator.validate(member("drama01", "12345678!", "a@example.com", "name")));
	}

	@Test
	void rejectsBadEmail() {
		assertNotNull(SignUpValidator.validate(member("drama01", "passw0rd!", "not-an-email", "name")));
		assertNotNull(SignUpValidator.validate(member("drama01", "passw0rd!", "a@examplecom", "name")));
		assertNotNull(SignUpValidator.validate(member("drama01", "passw0rd!", null, "name")));
	}

	@Test
	void rejectsBadName() {
		assertNotNull(SignUpValidator.validate(member("drama01", "passw0rd!", "a@example.com", "")));
		assertNotNull(SignUpValidator.validate(member("drama01", "passw0rd!", "a@example.com", "<script>")));
		assertNotNull(SignUpValidator.validate(member("drama01", "passw0rd!", "a@example.com", "열한글자가넘는닉네임이다")));
	}
}
