package com.forD.config;

import java.util.ArrayList;
import java.util.List;

import com.forD.security.social.SocialProfile;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.util.StringUtils;

//소셜 로그인 제공자 등록.
//ford.oauth.<제공자>.client-id / client-secret 을 둘 다 넣은 제공자만 켠다.
//하나도 없으면 소셜 로그인 없이 아이디/비밀번호 로그인만으로 앱이 뜬다.
@Configuration
public class SocialLoginConfig {

	@Bean
	@Conditional(AnyProviderConfigured.class)
	public ClientRegistrationRepository clientRegistrationRepository(Environment env) {
		return new InMemoryClientRegistrationRepository(registrations(env));
	}

	static List<ClientRegistration> registrations(Environment env) {
		List<ClientRegistration> list=new ArrayList<>();

		String googleId=env.getProperty("ford.oauth.google.client-id");
		String googleSecret=env.getProperty("ford.oauth.google.client-secret");
		if(StringUtils.hasText(googleId)&&StringUtils.hasText(googleSecret)) {
			list.add(CommonOAuth2Provider.GOOGLE.getBuilder(SocialProfile.GOOGLE)
					.clientId(googleId)
					.clientSecret(googleSecret)
					//openid 를 빼서 카카오와 같은 방식(사용자 정보 API 호출)으로 처리한다
					.scope("profile", "email")
					.build());
		}

		String kakaoId=env.getProperty("ford.oauth.kakao.client-id");
		String kakaoSecret=env.getProperty("ford.oauth.kakao.client-secret");
		if(StringUtils.hasText(kakaoId)&&StringUtils.hasText(kakaoSecret)) {
			//카카오는 Spring Security 에 기본 설정이 없어서 주소를 직접 적는다
			list.add(ClientRegistration.withRegistrationId(SocialProfile.KAKAO)
					.clientName("Kakao")
					.clientId(kakaoId)
					.clientSecret(kakaoSecret)
					.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
					.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
					.redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
					.scope(StringUtils.commaDelimitedListToStringArray(
							StringUtils.trimAllWhitespace(env.getProperty("ford.oauth.kakao.scope", "profile_nickname"))))
					.authorizationUri("https://kauth.kakao.com/oauth/authorize")
					.tokenUri("https://kauth.kakao.com/oauth/token")
					.userInfoUri("https://kapi.kakao.com/v2/user/me")
					.userNameAttributeName("id")
					.build());
		}
		return list;
	}

	//켜져 있는 제공자 이름 목록(google, kakao). 로그인 화면에서 버튼을 보여줄지 정하는 데 쓴다
	static List<String> enabledProviders(Environment env) {
		return registrations(env).stream().map(ClientRegistration::getRegistrationId).toList();
	}

	static class AnyProviderConfigured implements Condition {
		@Override
		public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
			return !registrations(context.getEnvironment()).isEmpty();
		}
	}
}
