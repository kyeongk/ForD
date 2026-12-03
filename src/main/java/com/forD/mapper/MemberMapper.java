package com.forD.mapper;

import java.util.List;

import com.forD.domain.Criteria;
import com.forD.domain.MemberVO;
import org.apache.ibatis.annotations.Param;

public interface MemberMapper {
	public MemberVO read(String userid);
	public void signUp(MemberVO member);
	//소셜 로그인
	public MemberVO findBySocial(@Param("provider") String provider, @Param("providerId") String providerId);
	public List<MemberVO> findByEmail(String userEmail);
	public void signUpSocial(MemberVO member);
	public void linkSocial(@Param("userid") String userid, @Param("provider") String provider, @Param("providerId") String providerId);
	public int unlinkSocial(@Param("userid") String userid, @Param("provider") String provider);
	public List<String> findSocialProviders(String userid);
	//이메일 인증 완료 표시. userEmail 이 지금 회원의 이메일과 같을 때만 표시되고, 표시됐으면 1
	public int markEmailVerified(@Param("userid") String userid, @Param("userEmail") String userEmail);
	public List<MemberVO> getMemberList(Criteria cri);
	public int getTotalMember(Criteria cri);
	public int remove(String userid);
	public int idDupliChk(MemberVO member);
	public int emailDupliChk(MemberVO member);
	public int countVerifiedEmail(@Param("userEmail") String userEmail);
	public String checkPw(String userid);
	public int modifyByUser(MemberVO member);
	public int modifyPwByUser(MemberVO member);
	public int removeByUser(MemberVO member);

}
