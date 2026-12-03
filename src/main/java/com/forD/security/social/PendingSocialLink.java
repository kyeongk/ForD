package com.forD.security.social;

import java.io.Serializable;

//"비밀번호를 확인하면 연결해 주겠다"고 잠시 기억해 둔 소셜 계정.
//소셜 로그인에는 성공했지만 같은 이메일의 기존 회원이 있어서, 그 회원 본인인지 확인을 기다리는 상태다.
//nickname 과 email 은 사용자가 연결 대신 새 계정으로 시작하기를 고를 때 쓴다.
public record PendingSocialLink(String provider, String providerId, String userid, String nickname, String email,
		long expiresAt, int failures) implements Serializable {
	//확인을 기다려 주는 시간과 비밀번호를 틀릴 수 있는 횟수
	public static final long VALID_MILLIS=10*60*1000L;
	public static final int MAX_FAILURES=5;

	public static PendingSocialLink of(String provider, String providerId, String userid, String nickname, String email) {
		return new PendingSocialLink(provider, providerId, userid, nickname, email, System.currentTimeMillis()+VALID_MILLIS, 0);
	}
	public boolean isExpired() {
		return System.currentTimeMillis()>expiresAt;
	}
	public PendingSocialLink failedOnce() {
		return new PendingSocialLink(provider, providerId, userid, nickname, email, expiresAt, failures+1);
	}
	public boolean hasTooManyFailures() {
		return failures>=MAX_FAILURES;
	}
}
