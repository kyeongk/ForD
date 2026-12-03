package com.forD.security.social;

import java.util.Map;

import lombok.Getter;

//소셜 로그인 제공자마다 다른 사용자 정보 응답을 같은 모양으로 맞춘 것
@Getter
public class SocialProfile {
	public static final String GOOGLE="google";
	public static final String KAKAO="kakao";

	private final String provider;
	private final String providerId;
	private final String nickname; //없을 수 있음
	private final String email;    //없을 수 있음 (카카오는 동의항목을 켜지 않으면 주지 않는다)
	//제공자가 "이 이메일은 본인 것이 확인됐다"고 알려줬는지. 확인된 이메일만 기존 회원과 이어 줄 근거로 쓴다
	private final boolean emailVerified;

	private SocialProfile(String provider, String providerId, String nickname, String email, boolean emailVerified) {
		this.provider=provider;
		this.providerId=providerId;
		this.nickname=blankToNull(nickname);
		this.email=blankToNull(email);
		this.emailVerified=this.email!=null&&emailVerified;
	}

	public static SocialProfile of(String provider, Map<String, Object> attributes) {
		if(GOOGLE.equals(provider)) {
			//{ "sub": "1234", "name": "홍길동", "email": "a@gmail.com", "email_verified": true, ... }
			return new SocialProfile(provider, text(attributes.get("sub")), text(attributes.get("name")),
					text(attributes.get("email")), isTrue(attributes.get("email_verified")));
		}
		if(KAKAO.equals(provider)) {
			//{ "id": 1234, "kakao_account": { "email": "a@kakao.com", "is_email_valid": true, "is_email_verified": true,
			//                               "profile": { "nickname": "길동" } } }
			Map<?, ?> account=map(attributes.get("kakao_account"));
			Map<?, ?> profile=map(account.get("profile"));
			return new SocialProfile(provider, text(attributes.get("id")), text(profile.get("nickname")),
					text(account.get("email")), isTrue(account.get("is_email_valid"))&&isTrue(account.get("is_email_verified")));
		}
		throw new IllegalArgumentException("지원하지 않는 소셜 로그인입니다: "+provider);
	}

	//화면에 보여줄 제공자 이름
	public static String label(String provider) {
		return KAKAO.equals(provider)?"카카오":"Google";
	}

	private static Map<?, ?> map(Object value) {
		return value instanceof Map<?, ?> m?m:Map.of();
	}
	private static String text(Object value) {
		return value==null?null:String.valueOf(value);
	}
	private static boolean isTrue(Object value) {
		return Boolean.TRUE.equals(value)||"true".equals(value);
	}
	private static String blankToNull(String value) {
		return value==null||value.isBlank()?null:value.strip();
	}
}
