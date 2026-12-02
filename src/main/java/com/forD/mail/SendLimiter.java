package com.forD.mail;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

//한 곳(IP)에서 메일 발송을 너무 많이 요청하지 못하게 한다.
//누구나 호출할 수 있는 "인증번호 받기"가 아무 주소로나 메일을 보내는 도구로 쓰이는 것을 줄이기 위한 장치다.
//서버 한 대의 메모리에만 기록하므로 재시작하면 초기화된다.
@Component
public class SendLimiter {
	static final int MAX_PER_WINDOW=10;
	static final long WINDOW_MILLIS=60*60*1000L;

	private final Map<String, Deque<Long>> requests=new ConcurrentHashMap<>();

	public boolean allow(String key) {
		return allow(key, System.currentTimeMillis());
	}

	boolean allow(String key, long now) {
		Deque<Long> times=requests.computeIfAbsent(key, k->new ArrayDeque<>());
		synchronized(times) {
			while(!times.isEmpty()&&now-times.peekFirst()>=WINDOW_MILLIS) {
				times.pollFirst();
			}
			if(times.size()>=MAX_PER_WINDOW) {
				return false;
			}
			times.addLast(now);
			return true;
		}
	}
}
