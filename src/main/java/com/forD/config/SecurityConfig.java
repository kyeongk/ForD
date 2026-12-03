package com.forD.config;

import javax.sql.DataSource;

import com.forD.security.CustomAccessDeniedHandler;
import com.forD.security.social.SocialLinkSession;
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
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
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
			PersistentTokenRepository tokenRepository, SocialUserService socialUserService, SocialLinkSession linkSession,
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
						"/member/signUp", "/member/idDupliChk", "/member/emailDupliChk", "/social/link", "/social/link/new",
						"/member/email/send", "/member/email/check",
						"/member/findPw", "/member/findPw/send", "/member/findPw/reset",
						"/record/list", "/record/search", "/record/get", "/epireview/public/**",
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
				.successHandler(socialLoginSuccessHandler(linkSession))
				.failureHandler(socialLoginFailureHandler()));
		}
		return http.build();
	}

	//마이페이지에서 계정을 연결하고 돌아온 경우에는 마이페이지로, 그 밖에는 평소 로그인처럼 원래 가려던 곳으로 보낸다
	private AuthenticationSuccessHandler socialLoginSuccessHandler(SocialLinkSession linkSession) {
		AuthenticationSuccessHandler normalLogin = new SavedRequestAwareAuthenticationSuccessHandler();
		return (request, response, authentication) -> {
			if (linkSession.takeLinked() != null) {
				response.sendRedirect(request.getContextPath() + "/member/myInfo?social=linked");
			} else {
				normalLogin.onAuthenticationSuccess(request, response, authentication);
			}
		};
	}

	//소셜 로그인이 끝까지 가지 못한 경우, 사유에 맞는 화면으로 보낸다 (사유는 SocialUserService 가 정한다)
	private AuthenticationFailureHandler socialLoginFailureHandler() {
		return (request, response, exception) -> {
			String code = exception instanceof OAuth2AuthenticationException oauth ? oauth.getError().getErrorCode() : "";
			String target = switch (code) {
				//같은 이메일의 기존 회원이 있음: 비밀번호를 확인하고 연결하는 화면으로
				case SocialUserService.LINK_REQUIRED -> "/social/link";
				case SocialUserService.EMAIL_EXISTS -> "/customLogin?socialError=email";
				//마이페이지에서 연결하려다 실패 (로그인은 유지된다)
				case SocialUserService.ALREADY_LINKED -> "/member/myInfo?social=taken";
				case SocialUserService.PROVIDER_IN_USE -> "/member/myInfo?social=inuse";
				default -> "/customLogin?socialError=fail";
			};
			response.sendRedirect(request.getContextPath() + target);
		};
	}
}
