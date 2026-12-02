package com.forD.mapper;

import java.util.Date;

import com.forD.domain.EmailCodeVO;
import org.apache.ibatis.annotations.Param;

//이메일로 보낸 인증번호 (이메일 + 용도마다 가장 최근 것 하나)
public interface EmailCodeMapper {
	public EmailCodeVO find(@Param("email") String email, @Param("purpose") String purpose);
	//이미 있는 번호를 새 번호로 바꾸고 시도 횟수를 0으로 되돌린다. 마지막 발송이 resendAfter 이전일 때만 바뀌고, 바뀌었으면 1
	public int replaceIfOlderThan(@Param("email") String email, @Param("purpose") String purpose,
			@Param("codeHash") String codeHash, @Param("expiresAt") Date expiresAt, @Param("sentAt") Date sentAt,
			@Param("resendAfter") Date resendAfter);
	//처음 보내는 번호를 저장한다. 이미 있으면 아무것도 하지 않고 0
	public int insertIfAbsent(@Param("email") String email, @Param("purpose") String purpose,
			@Param("codeHash") String codeHash, @Param("expiresAt") Date expiresAt, @Param("sentAt") Date sentAt);
	//시도 한 번을 기록한다. 횟수가 남아 있고 만료 전이면 1, 아니면 0
	public int claimAttempt(@Param("email") String email, @Param("purpose") String purpose,
			@Param("maxAttempts") int maxAttempts, @Param("now") Date now);
	//맞힌 인증번호를 지운다. 지워졌으면 1
	public int consume(@Param("email") String email, @Param("purpose") String purpose, @Param("codeHash") String codeHash);
	public int remove(@Param("email") String email, @Param("purpose") String purpose);
}
