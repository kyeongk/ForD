package com.forD.mapper;

import java.util.Date;

import com.forD.domain.EmailCodeVO;
import org.apache.ibatis.annotations.Param;

//이메일로 보낸 인증번호 (이메일 + 용도마다 가장 최근 것 하나)
public interface EmailCodeMapper {
	public EmailCodeVO find(@Param("email") String email, @Param("purpose") String purpose);
	//새 인증번호 저장. 이미 있으면 덮어쓰고 틀린 횟수도 0으로 되돌린다
	public void save(@Param("email") String email, @Param("purpose") String purpose,
			@Param("codeHash") String codeHash, @Param("expiresAt") Date expiresAt, @Param("sentAt") Date sentAt);
	public int addFailure(@Param("email") String email, @Param("purpose") String purpose);
	public int remove(@Param("email") String email, @Param("purpose") String purpose);
}
