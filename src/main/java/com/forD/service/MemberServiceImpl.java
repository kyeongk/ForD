package com.forD.service;


import java.util.List;

import com.forD.domain.AuthVO;
import com.forD.domain.Criteria;
import com.forD.domain.MemberVO;
import com.forD.mail.MailService;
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

	@Setter(onMethod_ = @Autowired)
	private MailService mailService;

	//회원가입
	@Transactional
	@Override
	public void signUp(MemberVO member) {
		if(mapper.idDupliChk(member)==0&&emailDupliChk(member)==0) {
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
	//메일 인증을 쓰는 동안에는 "인증까지 마친" 회원만 그 이메일의 주인으로 본다.
	//인증하지 않은 계정까지 세면, 남의 이메일을 적어 두기만 해도 진짜 주인이 그 이메일로 가입하지 못하게 된다.
	//(새로 가입하는 사람은 인증번호로 주인임을 증명하므로, 인증 안 된 계정이 같은 이메일을 적어 둔 것은 막을 이유가 없다)
	//메일 인증을 쓰지 않을 때는 아무도 인증할 수 없으므로 예전처럼 같은 이메일이 하나라도 있으면 중복이다.
	@Override
	public int emailDupliChk(MemberVO member) {
		return mailService.isEnabled()?mapper.countVerifiedEmail(member.getUserEmail()):mapper.emailDupliChk(member);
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
