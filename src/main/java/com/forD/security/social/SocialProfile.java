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

	private SocialProfile(String provider, String providerId, String nickname, String email) {
		this.provider=provider;
		this.providerId=providerId;
		this.nickname=blankToNull(nickname);
		this.email=blankToNull(email);
	}

	public static SocialProfile of(String provider, Map<String, Object> attributes) {
		if(GOOGLE.equals(provider)) {
			//{ "sub": "1234", "name": "홍길동", "email": "a@gmail.com", ... }
			return new SocialProfile(provider, text(attributes.get("sub")), text(attributes.get("name")), text(attributes.get("email")));
		}
		if(KAKAO.equals(provider)) {
			//{ "id": 1234, "kakao_account": { "email": "a@kakao.com", "profile": { "nickname": "길동" } } }
			Map<?, ?> account=map(attributes.get("kakao_account"));
			Map<?, ?> profile=map(account.get("profile"));
			return new SocialProfile(provider, text(attributes.get("id")), text(profile.get("nickname")), text(account.get("email")));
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
	private static String blankToNull(String value) {
		return value==null||value.isBlank()?null:value.strip();
	}
}
