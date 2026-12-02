package com.forD.domain;

import java.util.Date;
import java.util.List;

import lombok.Data;

@Data
public class MemberVO {
	private String userid;
	private String userpw;
	private String uname;
	private String userEmail;
	private boolean enabled;
	private Date regDate;
	private Date updateDate;
	private List<AuthVO> authList;
	private AuthVO authvo;
	//가입 경로. 소셜 로그인으로 가입해 비밀번호가 없는 회원만 값이 있다 (google/kakao)
	private String provider;

	//소셜 로그인으로 가입한 회원인지(= 비밀번호로 로그인할 수 없는 회원)
	public boolean isSocial() {
		return provider!=null&&!provider.isEmpty();
	}
}
