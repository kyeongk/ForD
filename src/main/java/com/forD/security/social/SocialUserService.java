package com.forD.security.social;

import java.util.UUID;

import com.forD.domain.AuthVO;
import com.forD.domain.MemberVO;
import com.forD.mapper.MemberAuthMapper;
import com.forD.mapper.MemberMapper;
import com.forD.security.domain.CustomUser;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

//소셜 로그인에 성공한 사용자를 우리 회원으로 연결한다.
//처음 온 사용자는 회원으로 가입시키고, 다시 온 사용자는 기존 회원을 찾아 돌려준다.
@Service
public class SocialUserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User>{
	//같은 이메일로 가입한 회원이 이미 있을 때의 에러 코드
	public static final String EMAIL_EXISTS="email_exists";
	private static final int UNAME_MAX_LENGTH=20;

	private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;
	private final MemberMapper memberMapper;
	private final MemberAuthMapper authMapper;
	private final PasswordEncoder passwordEncoder;

	@Autowired
	public SocialUserService(MemberMapper memberMapper, MemberAuthMapper authMapper, PasswordEncoder passwordEncoder) {
		this(new DefaultOAuth2UserService(), memberMapper, authMapper, passwordEncoder);
	}
	//테스트에서 제공자 호출 부분(delegate)을 바꿔 끼울 수 있게 열어둔 생성자
	SocialUserService(OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate, MemberMapper memberMapper, MemberAuthMapper authMapper, PasswordEncoder passwordEncoder) {
		this.delegate=delegate;
		this.memberMapper=memberMapper;
		this.authMapper=authMapper;
		this.passwordEncoder=passwordEncoder;
	}

	@Transactional
	@Override
	public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException{
		//제공자(구글/카카오)에서 사용자 정보를 받아온다
		OAuth2User oauth2User=delegate.loadUser(userRequest);
		String provider=userRequest.getClientRegistration().getRegistrationId();
		SocialProfile profile=SocialProfile.of(provider, oauth2User.getAttributes());
		if(profile.getProviderId()==null) {
			throw new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info"), "사용자 고유번호를 받지 못했습니다.");
		}

		MemberVO member=memberMapper.findBySocial(provider, profile.getProviderId());
		if(member==null) {
			member=signUp(profile);
		}
		return new CustomUser(member, oauth2User.getAttributes());
	}

	private MemberVO signUp(SocialProfile profile) {
		//같은 이메일의 회원이 이미 있으면 자동으로 합치지 않고 막는다.
		//이메일만 같다고 계정을 이어 주면 남의 계정에 들어갈 수 있는 길이 되기 때문이다.
		if(profile.getEmail()!=null) {
			MemberVO probe=new MemberVO();
			probe.setUserEmail(profile.getEmail());
			if(memberMapper.emailDupliChk(probe)>0) {
				throw new OAuth2AuthenticationException(new OAuth2Error(EMAIL_EXISTS), "이미 가입된 이메일입니다.");
			}
		}

		MemberVO member=new MemberVO();
		member.setUserid(profile.getProvider()+"_"+profile.getProviderId());
		//소셜 회원은 비밀번호로 로그인하지 않는다. 아무도 모르는 임의의 값을 넣어 아이디/비밀번호 로그인을 막아 둔다
		member.setUserpw(passwordEncoder.encode(UUID.randomUUID().toString()));
		member.setUname(displayName(profile));
		member.setUserEmail(profile.getEmail());
		member.setProvider(profile.getProvider());
		member.setProviderId(profile.getProviderId());
		memberMapper.signUpSocial(member);

		AuthVO auth=new AuthVO();
		auth.setUserid(member.getUserid());
		auth.setAuth("ROLE_USER");
		authMapper.signUp(auth);

		//권한 목록까지 채워진 회원 정보를 다시 읽는다
		return memberMapper.findBySocial(profile.getProvider(), profile.getProviderId());
	}

	//닉네임이 없으면 기본 이름을 쓰고, 컬럼 길이를 넘으면 자른다(이모지가 중간에 잘리지 않게 코드포인트 단위로)
	static String displayName(SocialProfile profile) {
		String name=profile.getNickname();
		if(name==null) {
			return SocialProfile.label(profile.getProvider())+" 사용자";
		}
		if(name.codePointCount(0, name.length())>UNAME_MAX_LENGTH) {
			name=name.substring(0, name.offsetByCodePoints(0, UNAME_MAX_LENGTH));
		}
		return name;
	}
}
