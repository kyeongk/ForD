package com.forD.security.domain;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

import com.forD.domain.MemberVO;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

//로그인한 사용자. 아이디/비밀번호 로그인과 소셜 로그인 모두 이 타입을 principal 로 쓴다.
//그래서 화면과 @PreAuthorize 의 principal.username 이 로그인 방식에 상관없이 회원 아이디가 된다.
@Getter
@Setter
@ToString
public class CustomUser extends User implements OAuth2User{
	private static final long serialVersionUID=1L;
	private MemberVO member;
	//소셜 로그인일 때 제공자가 내려준 사용자 정보. 아이디/비밀번호 로그인이면 비어 있다
	private Map<String, Object> attributes=Collections.emptyMap();

	public CustomUser(String username, String password,Collection<? extends GrantedAuthority> authorities) {
		super(username, password, authorities);
	}
	public CustomUser(MemberVO vo) {
		super(vo.getUserid(), vo.getUserpw(), vo.getAuthList().stream().map(auth->new SimpleGrantedAuthority(auth.getAuth())).collect(Collectors.toList()));
		this.member=vo;
	}
	public CustomUser(MemberVO vo, Map<String, Object> attributes) {
		this(vo);
		this.attributes=attributes;
	}

	//OAuth2User: 사용자를 식별하는 이름. 회원 아이디를 쓴다
	@Override
	public String getName() {
		return getUsername();
	}
}
