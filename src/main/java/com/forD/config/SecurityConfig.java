package com.forD.config;

import javax.sql.DataSource;

import com.forD.security.CustomAccessDeniedHandler;
import com.forD.security.social.SocialUserService;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.rememberme.JdbcTokenRepositoryImpl;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;

import jakarta.servlet.DispatcherType;

//기존 security-context.xml 을 옮긴 설정
@Configuration
@EnableMethodSecurity(securedEnabled = true)
public class SecurityConfig {

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public AccessDeniedHandler customAccessDenied() {
		return new CustomAccessDeniedHandler();
	}

	//remember-me 토큰을 persistent_logins 테이블에 저장
	@Bean
	public PersistentTokenRepository persistentTokenRepository(DataSource dataSource) {
		JdbcTokenRepositoryImpl repository = new JdbcTokenRepositoryImpl();
		repository.setDataSource(dataSource);
		return repository;
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http, UserDetailsService userDetailsService,
			PersistentTokenRepository tokenRepository, SocialUserService socialUserService,
			ObjectProvider<ClientRegistrationRepository> socialRegistrations) throws Exception {
		http
			.authorizeHttpRequests(auth -> auth
				//JSP 렌더링(forward)과 에러 페이지는 원래 요청에서 이미 검사했으므로 통과
				.dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
				//관리자 전용: 회원 관리, 드라마/게시판 등록·수정·삭제, 파일 업로드·삭제
				.requestMatchers("/member/memberList", "/member/modify", "/member/remove",
						"/record/register", "/record/modify", "/record/remove", "/record/removeAll",
						"/record/dramaDupliChk", "/record/listForAdmin", "/record/record/listForAdmin",
						"/adminBoardRegister", "/adminBoardModify", "/adminBoardRemove",
						"/uploadAjaxAction", "/deleteFile").hasRole("ADMIN")
				//로그인 없이 볼 수 있는 화면과 그 화면이 쓰는 요청만 공개
				.requestMatchers("/", "/resources/**", "/favicon.ico", "/accessError", "/customLogout",
						"/member/signUp", "/member/idDupliChk", "/member/emailDupliChk",
						"/record/list", "/record/search", "/record/get",
						"/notice", "/FAQ", "/display").permitAll()
				//그 외에는 전부 로그인 필요 (새 URL을 추가하면 기본적으로 막힘)
				.anyRequest().authenticated())
			.formLogin(form -> form
				.loginPage("/customLogin")
				.loginProcessingUrl("/login")
				.permitAll())
			.logout(logout -> logout
				.logoutUrl("/customLogout")
				.invalidateHttpSession(true)
				.deleteCookies("remember-me", "JSESSIONID")
				.logoutSuccessUrl("/"))
			.rememberMe(remember -> remember
				.tokenRepository(tokenRepository)
				.userDetailsService(userDetailsService)
				.tokenValiditySeconds(2419200)) //4주
			.exceptionHandling(ex -> ex.accessDeniedHandler(customAccessDenied()));

		//소셜 로그인은 제공자 키가 설정돼 있을 때만 켠다 (SocialLoginConfig 참고)
		if (socialRegistrations.getIfAvailable() != null) {
			http.oauth2Login(oauth -> oauth
				.loginPage("/customLogin")
				.userInfoEndpoint(userInfo -> userInfo.userService(socialUserService))
				.failureHandler(socialLoginFailureHandler()));
		}
		return http.build();
	}

	//소셜 로그인 실패 시 로그인 화면으로 돌려보내면서 이유를 알려준다
	private AuthenticationFailureHandler socialLoginFailureHandler() {
		return (request, response, exception) -> {
			boolean emailExists = exception instanceof OAuth2AuthenticationException oauth
					&& SocialUserService.EMAIL_EXISTS.equals(oauth.getError().getErrorCode());
			response.sendRedirect(request.getContextPath() + "/customLogin?socialError=" + (emailExists ? "email" : "fail"));
		};
	}
}
