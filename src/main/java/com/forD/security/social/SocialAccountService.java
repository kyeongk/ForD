package com.forD.security.social;

import java.util.List;

import com.forD.domain.MemberVO;
import com.forD.mail.MailService;
import com.forD.mapper.MemberMapper;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.AllArgsConstructor;

//회원에 연결된 소셜 계정 관리: 비밀번호 확인 후 연결, 연결 해제, 목록
@Service
@AllArgsConstructor
public class SocialAccountService {
	public enum LinkResult { LINKED, WRONG_PASSWORD, CANNOT_LINK }
	public enum UnlinkResult { UNLINKED, NOT_LINKED, LAST_LOGIN_METHOD }

	private MemberMapper memberMapper;
	private PasswordEncoder passwordEncoder;
	private MailService mailService;

	//회원에 연결된 서비스 목록 (google, kakao)
	public List<String> linkedProviders(String userid) {
		return memberMapper.findSocialProviders(userid);
	}

	//같은 이메일의 기존 회원이 본인인지 비밀번호로 확인하고, 맞으면 기다리던 소셜 계정을 연결한다
	@Transactional
	public LinkResult confirmLink(PendingSocialLink pending, String rawPassword) {
		MemberVO member=memberMapper.read(pending.userid());
		if(member==null||member.isSocial()) {
			return LinkResult.CANNOT_LINK;
		}
		//연결을 제안한 근거는 "제공자가 확인해 준 이메일 = 이 회원의 이메일"이었다.
		//기다리는 사이에 회원의 이메일이 바뀌었다면 그 근거가 사라졌으므로 연결하지 않는다
		if(pending.email()==null||!pending.email().equalsIgnoreCase(member.getUserEmail())) {
			return LinkResult.CANNOT_LINK;
		}
		if(rawPassword==null||!passwordEncoder.matches(rawPassword, member.getUserpw())) {
			return LinkResult.WRONG_PASSWORD;
		}
		//기다리는 사이에 다른 경로로 연결이 끝났거나, 이 회원이 같은 서비스의 다른 계정을 이미 쓰고 있으면 연결하지 않는다
		MemberVO alreadyLinked=memberMapper.findBySocial(pending.provider(), pending.providerId());
		if(alreadyLinked!=null) {
			return alreadyLinked.getUserid().equals(member.getUserid())?LinkResult.LINKED:LinkResult.CANNOT_LINK;
		}
		if(memberMapper.findSocialProviders(member.getUserid()).contains(pending.provider())) {
			return LinkResult.CANNOT_LINK;
		}
		memberMapper.linkSocial(member.getUserid(), pending.provider(), pending.providerId());
		//제공자가 확인해 준 이메일의 주인이 이 계정의 비밀번호도 알고 있으므로, 이 회원의 이메일도 인증된 것으로 본다
		memberMapper.markEmailVerified(member.getUserid(), pending.email());
		mailService.sendSocialLinkedNotice(member.getUserEmail(), member.getUserid(), SocialProfile.label(pending.provider()));
		return LinkResult.LINKED;
	}

	//연결 해제. 소셜로 가입해 비밀번호가 없는 회원의 마지막 연결은 끊지 않는다(끊으면 로그인할 방법이 없어진다)
	@Transactional
	public UnlinkResult unlink(String userid, String provider) {
		List<String> providers=memberMapper.findSocialProviders(userid);
		if(!providers.contains(provider)) {
			return UnlinkResult.NOT_LINKED;
		}
		MemberVO member=memberMapper.read(userid);
		if(member.isSocial()&&providers.size()<=1) {
			return UnlinkResult.LAST_LOGIN_METHOD;
		}
		memberMapper.unlinkSocial(userid, provider);
		return UnlinkResult.UNLINKED;
	}
}
