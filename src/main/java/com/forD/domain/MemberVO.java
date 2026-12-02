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
	//소셜 로그인으로 가입한 회원만 값이 있다 (provider: google/kakao, providerId: 그 서비스의 사용자 고유번호)
	private String provider;
	private String providerId;

	public boolean isSocial() {
		return provider!=null&&!provider.isEmpty();
	}


}
