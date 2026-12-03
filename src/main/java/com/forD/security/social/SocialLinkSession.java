package com.forD.security.social;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpSession;

//소셜 계정 연결 과정에서 요청 사이에 기억해야 하는 것을 세션에 보관한다.
//제공자 화면에 다녀오는 동안(리다이렉트) 값이 이어져야 해서 세션을 쓴다.
@Component
public class SocialLinkSession {
	static final String INTENT="ford.social.linkIntent";
	static final String PENDING="ford.social.pendingLink";
	static final String LINKED="ford.social.linked";

	private HttpSession session(boolean create) {
		if(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
			return attributes.getRequest().getSession(create);
		}
		return null;
	}
	private Object take(String name) {
		HttpSession session=session(false);
		if(session==null) {
			return null;
		}
		Object value=session.getAttribute(name);
		session.removeAttribute(name);
		return value;
	}

	//마이페이지에서 "연결하기"를 누른 회원. 이 표시가 있어야 로그인된 회원에게 소셜 계정을 붙인다
	public void startLink(String userid) {
		session(true).setAttribute(INTENT, userid);
	}
	public String takeLinkIntent() {
		return (String)take(INTENT);
	}

	//마이페이지 연결이 끝났다는 표시(성공 후 돌아갈 화면을 정하는 데 쓴다)
	public void markLinked(String provider) {
		session(true).setAttribute(LINKED, provider);
	}
	public String takeLinked() {
		return (String)take(LINKED);
	}

	//비밀번호 확인을 기다리는 연결. 시간이 지났으면 없는 것으로 본다
	public void savePending(PendingSocialLink pending) {
		session(true).setAttribute(PENDING, pending);
	}
	public PendingSocialLink getPending() {
		HttpSession session=session(false);
		if(session==null||!(session.getAttribute(PENDING) instanceof PendingSocialLink pending)) {
			return null;
		}
		if(pending.isExpired()) {
			session.removeAttribute(PENDING);
			return null;
		}
		return pending;
	}
	public void clearPending() {
		take(PENDING);
	}
}
