package com.forD.mapper;

import java.util.Date;

import com.forD.domain.EmailCodeVO;
import org.apache.ibatis.annotations.Param;

//이메일로 보낸 인증번호 (이메일 + 용도마다 가장 최근 것 하나)
public interface EmailCodeMapper {
	public EmailCodeVO find(@Param("email") String email, @Param("purpose") String purpose);
	//새 인증번호 저장. 이미 있으면 덮어쓴다. carryFailuresSince 이후에 보낸 번호가 있었다면 시도 횟수는 이어서 센다
	public void save(@Param("email") String email, @Param("purpose") String purpose,
			@Param("codeHash") String codeHash, @Param("expiresAt") Date expiresAt, @Param("sentAt") Date sentAt,
			@Param("carryFailuresSince") Date carryFailuresSince);
	//시도 한 번을 기록한다. 횟수가 남아 있고 만료 전이면 1, 아니면 0
	public int claimAttempt(@Param("email") String email, @Param("purpose") String purpose,
			@Param("maxAttempts") int maxAttempts, @Param("now") Date now);
	//맞힌 인증번호를 지운다. 지워졌으면 1
	public int consume(@Param("email") String email, @Param("purpose") String purpose, @Param("codeHash") String codeHash);
	public int remove(@Param("email") String email, @Param("purpose") String purpose);
}
