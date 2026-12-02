package com.forD.service;


import java.util.List;

import com.forD.domain.AuthVO;
import com.forD.domain.Criteria;
import com.forD.domain.MemberVO;
import com.forD.mapper.MemberAuthMapper;
import com.forD.mapper.MemberMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.AllArgsConstructor;
import lombok.Setter;


@Service
@AllArgsConstructor
public class MemberServiceImpl implements MemberService{
	@Setter(onMethod_ = {@Autowired})
	private MemberMapper mapper;
	
	@Setter(onMethod_ = {@Autowired})
	private MemberAuthMapper authMapper;
	
	@Setter(onMethod_ = @Autowired)
	private PasswordEncoder pwencoder;
	
	//회원가입
	@Transactional
	@Override
	public void signUp(MemberVO member) {
		if(mapper.idDupliChk(member)==0&&mapper.emailDupliChk(member)==0) {
			String encPw=pwencoder.encode(member.getUserpw());
			member.setUserpw(encPw);
			mapper.signUp(member);
			AuthVO auth=new AuthVO();
			auth.setUserid(member.getUserid());
			auth.setAuth("ROLE_USER");
			authMapper.signUp(auth);
		}
	}
	//회원 목록(페이징 있음)
	@Override
	public List<MemberVO> getMemberList(Criteria cri){
		return mapper.getMemberList(cri);
	}
	//전체게시물 수 구하기
	@Override
	public int getTotalMember(Criteria cri) {
		return mapper.getTotalMember(cri);
	}
	//회원정보보기
	@Override
	public MemberVO read(String userid) {
		return mapper.read(userid);
	}
	//아이디, 이메일 중복 확인
	@Override
	public int idDupliChk(MemberVO member) {
		return mapper.idDupliChk(member);
	}
	@Override
	public int emailDupliChk(MemberVO member) {
		return mapper.emailDupliChk(member);
	}
	//회원탈퇴시 비밀번호 확인
	@Override
	public String checkPw(String userid) {
		return mapper.checkPw(userid);
	}
	//사용자의 회원수정
	@Override
	public boolean modifyByUser(MemberVO member) {
		//닉네임과 이메일만 바꾼다. 이메일을 비워 보내면 빈 문자열 대신 null 로 저장한다(소셜 회원)
		if(member.getUserEmail()!=null&&member.getUserEmail().isBlank()) {
			member.setUserEmail(null);
		}
		return mapper.modifyByUser(member)==1;
	}
	@Override
	public boolean modifyPwByUser(MemberVO member) {
		//소셜 로그인 회원은 비밀번호를 쓰지 않으므로 바꿀 수 없다
		MemberVO saved=mapper.read(member.getUserid());
		if(saved==null||saved.isSocial()) {
			return false;
		}
		String encPw=pwencoder.encode(member.getUserpw());
		member.setUserpw(encPw);
		return mapper.modifyPwByUser(member)==1;
	}
	//사용자의 회원탈퇴
	@Override
	public boolean removeByUser(MemberVO member) {
		return mapper.removeByUser(member)==1;
	}
	
	//회원등급 수정
	@Transactional
	@Override
	public void modify(String auth,String userid) {
		
		authMapper.modify(auth, userid);
		
	}
	
	@Transactional
	@Override
	public void modify(AuthVO auth) {
		
		authMapper.modify(auth);
		
	}
	
	//회원삭제
	@Transactional
	@Override
	public void delete(String userid) {
		MemberVO vo=mapper.read(userid);
		if(mapper.checkPw(userid).equals(vo.getUserpw())) {
			mapper.remove(userid);
		}
		
		
	}

}
