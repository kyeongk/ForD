package com.forD.security.social;

import java.util.List;
import java.util.UUID;

import com.forD.domain.AuthVO;
import com.forD.domain.MemberVO;
import com.forD.mail.MailService;
import com.forD.mapper.MemberAuthMapper;
import com.forD.mapper.MemberMapper;
import com.forD.security.domain.CustomUser;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.RememberMeAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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
//
// 1. 마이페이지에서 "연결하기"를 누르고 온 회원이면 -> 그 회원에 이 소셜 계정을 연결
// 2. 이미 연결된 소셜 계정이면                     -> 연결된 회원으로 로그인
// 3. 처음 보는 소셜 계정인데 같은 이메일의 회원이 있으면
//    이메일만 같다고 합치지는 않는다. "양쪽 모두 그 이메일의 주인임이 확인됐을 때"만 바로 합친다.
//    3-1. 제공자가 확인해 주지 않은 이메일              -> 연결하지 않음 (기존 방식으로 로그인 후 마이페이지에서 연결하도록 안내)
//    3-2. 우리 쪽에서도 인증된 이메일의 회원이 한 명     -> 바로 연결하고 로그인
//    3-3. 인증되지 않은 일반 가입 회원이 한 명           -> 그 회원의 비밀번호를 확인한 뒤 연결 (SocialLinkController)
//    3-4. 그 밖에 인증되지 않은 회원뿐                   -> 인증 안 된 계정이 이메일을 차지하지 못하게, 새 회원으로 가입
// 4. 그 외                                          -> 새 회원으로 가입
@Service
public class SocialUserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User>{
	//실패 사유. SecurityConfig 의 실패 핸들러가 이 코드를 보고 보낼 화면을 정한다
	public static final String LINK_REQUIRED="link_required";      //3-3
	public static final String EMAIL_EXISTS="email_exists";        //3-1 등 연결해 줄 수 없는 경우
	public static final String ALREADY_LINKED="already_linked";    //다른 회원에 연결된 소셜 계정을 연결하려 함
	public static final String PROVIDER_IN_USE="provider_in_use";  //이 회원은 같은 서비스의 다른 계정을 이미 연결함
	private static final int UNAME_MAX_LENGTH=20;

	private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;
	private final MemberMapper memberMapper;
	private final MemberAuthMapper authMapper;
	private final PasswordEncoder passwordEncoder;
	private final SocialLinkSession linkSession;
	private final MailService mailService;

	@Autowired
	public SocialUserService(MemberMapper memberMapper, MemberAuthMapper authMapper, PasswordEncoder passwordEncoder,
			SocialLinkSession linkSession, MailService mailService) {
		this(new DefaultOAuth2UserService(), memberMapper, authMapper, passwordEncoder, linkSession, mailService);
	}
	//테스트에서 제공자 호출 부분(delegate)을 바꿔 끼울 수 있게 열어둔 생성자
	SocialUserService(OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate, MemberMapper memberMapper, MemberAuthMapper authMapper,
			PasswordEncoder passwordEncoder, SocialLinkSession linkSession, MailService mailService) {
		this.delegate=delegate;
		this.memberMapper=memberMapper;
		this.authMapper=authMapper;
		this.passwordEncoder=passwordEncoder;
		this.linkSession=linkSession;
		this.mailService=mailService;
	}

	//실패는 트랜잭션을 되돌릴 일이 없도록 모두 DB 를 바꾸기 전에 던진다
	@Transactional
	@Override
	public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException{
		//제공자(구글/카카오)에서 사용자 정보를 받아온다
		OAuth2User oauth2User=delegate.loadUser(userRequest);
		String provider=userRequest.getClientRegistration().getRegistrationId();
		SocialProfile profile=SocialProfile.of(provider, oauth2User.getAttributes());
		if(profile.getProviderId()==null) {
			throw fail("invalid_user_info", "사용자 고유번호를 받지 못했습니다.");
		}
		MemberVO linked=memberMapper.findBySocial(provider, profile.getProviderId());

		//1. 마이페이지에서 연결하러 온 회원
		String linkingUserid=linkingMember();
		if(linkingUserid!=null) {
			if(linked!=null&&!linked.getUserid().equals(linkingUserid)) {
				throw fail(ALREADY_LINKED, "다른 회원에 연결된 소셜 계정입니다.");
			}
			if(linked==null) {
				if(memberMapper.findSocialProviders(linkingUserid).contains(provider)) {
					throw fail(PROVIDER_IN_USE, "이미 같은 서비스의 다른 계정이 연결되어 있습니다.");
				}
				link(memberMapper.read(linkingUserid), provider, profile.getProviderId());
			}
			linkSession.markLinked(provider);
			return new CustomUser(memberMapper.read(linkingUserid), oauth2User.getAttributes());
		}

		//2. 이미 연결된 소셜 계정
		if(linked!=null) {
			return new CustomUser(linked, oauth2User.getAttributes());
		}

		//3. 같은 이메일의 회원이 있는 경우
		if(profile.getEmail()!=null) {
			List<MemberVO> sameEmail=memberMapper.findByEmail(profile.getEmail());
			if(!sameEmail.isEmpty()) {
				//3-1
				if(!profile.isEmailVerified()) {
					throw fail(EMAIL_EXISTS, "이미 가입된 이메일입니다.");
				}
				List<MemberVO> verified=sameEmail.stream().filter(MemberVO::isEmailVerified).toList();
				//3-2
				if(verified.size()==1) {
					MemberVO member=verified.get(0);
					if(memberMapper.findSocialProviders(member.getUserid()).contains(provider)) {
						throw fail(EMAIL_EXISTS, "이 회원은 같은 서비스의 다른 계정을 이미 연결했습니다.");
					}
					link(member, provider, profile.getProviderId());
					return new CustomUser(memberMapper.read(member.getUserid()), oauth2User.getAttributes());
				}
				if(verified.size()>1) {
					throw fail(EMAIL_EXISTS, "이미 가입된 이메일입니다.");
				}
				//3-3
				if(sameEmail.size()==1&&!sameEmail.get(0).isSocial()) {
					linkSession.savePending(PendingSocialLink.of(provider, profile.getProviderId(), sameEmail.get(0).getUserid(),
							profile.getNickname(), profile.getEmail()));
					throw fail(LINK_REQUIRED, "기존 회원의 비밀번호 확인이 필요합니다.");
				}
				//3-4: 아래에서 새 회원으로 가입
			}
		}

		//4. 새 회원
		return new CustomUser(signUp(provider, profile.getProviderId(), profile.getNickname(), profile.getEmail(), profile.isEmailVerified()),
				oauth2User.getAttributes());
	}

	//3-3 에서 "기존 계정은 내 것이 아니다"를 고른 경우: 기다리던 소셜 계정으로 새 회원을 만든다.
	//제공자가 확인해 준 이메일일 때만 3-3 에 오므로 새 회원의 이메일은 인증된 것으로 기록한다.
	@Transactional
	public MemberVO signUpFromPending(PendingSocialLink pending) {
		MemberVO linked=memberMapper.findBySocial(pending.provider(), pending.providerId());
		if(linked!=null) {
			return linked;
		}
		return signUp(pending.provider(), pending.providerId(), pending.nickname(), pending.email(), true);
	}

	//마이페이지에서 연결을 시작했고, 지금도 그 회원으로 직접 로그인되어 있을 때만 그 회원 아이디를 돌려준다.
	//"로그인 유지"(remember-me)로만 들어와 있는 상태는 인정하지 않는다(SocialLinkController 의 설명 참고)
	private String linkingMember() {
		String intent=linkSession.takeLinkIntent();
		Authentication current=SecurityContextHolder.getContext().getAuthentication();
		boolean loggedIn=current!=null&&current.isAuthenticated()
				&&!(current instanceof AnonymousAuthenticationToken)&&!(current instanceof RememberMeAuthenticationToken);
		return intent!=null&&loggedIn&&intent.equals(current.getName())?intent:null;
	}

	//연결하고, 회원에게 메일로 알린다(본인이 한 일이 아니면 알아챌 수 있도록. 메일이 꺼져 있거나 이메일이 없으면 보내지 않는다)
	private void link(MemberVO member, String provider, String providerId) {
		memberMapper.linkSocial(member.getUserid(), provider, providerId);
		mailService.sendSocialLinkedNotice(member.getUserEmail(), member.getUserid(), SocialProfile.label(provider));
	}

	private MemberVO signUp(String provider, String providerId, String nickname, String email, boolean emailVerified) {
		MemberVO member=new MemberVO();
		member.setUserid(provider+"_"+providerId);
		//소셜로 가입한 회원은 비밀번호로 로그인하지 않는다. 아무도 모르는 임의의 값을 넣어 아이디/비밀번호 로그인을 막아 둔다
		member.setUserpw(passwordEncoder.encode(UUID.randomUUID().toString()));
		member.setUname(displayName(provider, nickname));
		member.setUserEmail(email);
		member.setEmailVerified(email!=null&&emailVerified);
		member.setProvider(provider);
		memberMapper.signUpSocial(member);
		memberMapper.linkSocial(member.getUserid(), provider, providerId);

		AuthVO auth=new AuthVO();
		auth.setUserid(member.getUserid());
		auth.setAuth("ROLE_USER");
		authMapper.signUp(auth);

		//권한 목록까지 채워진 회원 정보를 다시 읽는다
		return memberMapper.read(member.getUserid());
	}

	private static OAuth2AuthenticationException fail(String code, String message) {
		return new OAuth2AuthenticationException(new OAuth2Error(code), message);
	}

	//닉네임이 없으면 기본 이름을 쓰고, 컬럼 길이를 넘으면 자른다(이모지가 중간에 잘리지 않게 코드포인트 단위로)
	static String displayName(String provider, String nickname) {
		if(nickname==null||nickname.isBlank()) {
			return SocialProfile.label(provider)+" 사용자";
		}
		String name=nickname.strip();
		if(name.codePointCount(0, name.length())>UNAME_MAX_LENGTH) {
			name=name.substring(0, name.offsetByCodePoints(0, UNAME_MAX_LENGTH));
		}
		return name;
	}
}
