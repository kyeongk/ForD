package com.forD.mail;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

//한 곳(IP)에서 인증번호 관련 요청을 너무 많이 하지 못하게 한다.
// - 발송: 누구나 호출할 수 있는 "인증번호 받기"가 아무 주소로나 메일을 보내는 도구로 쓰이는 것을 줄인다
// - 확인: 여러 계정을 돌아가며 인증번호를 맞혀 보는 것을 줄인다
//서버 한 대의 메모리에만 기록하므로 재시작하면 초기화된다.
@Component
public class SendLimiter {
	public static final int MAX_SENDS=10;
	public static final int MAX_CHECKS=30;
	static final long WINDOW_MILLIS=60*60*1000L;

	private final Map<String, Deque<Long>> requests=new ConcurrentHashMap<>();

	//한 시간에 MAX_SENDS 번까지 발송 요청을 허용
	public boolean allowSend(String source) {
		return allow("send:"+source, MAX_SENDS, System.currentTimeMillis());
	}
	//한 시간에 MAX_CHECKS 번까지 확인 요청을 허용
	public boolean allowCheck(String source) {
		return allow("check:"+source, MAX_CHECKS, System.currentTimeMillis());
	}

	boolean allow(String key, int max, long now) {
		Deque<Long> times=requests.computeIfAbsent(key, k->new ArrayDeque<>());
		synchronized(times) {
			while(!times.isEmpty()&&now-times.peekFirst()>=WINDOW_MILLIS) {
				times.pollFirst();
			}
			if(times.size()>=max) {
				return false;
			}
			times.addLast(now);
			return true;
		}
	}
}
