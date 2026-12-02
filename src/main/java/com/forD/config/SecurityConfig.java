package com.forD.config;

import javax.sql.DataSource;

import com.forD.security.CustomAccessDeniedHandler;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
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
			PersistentTokenRepository tokenRepository) throws Exception {
		http
			.authorizeHttpRequests(auth -> auth
				//JSP 렌더링(forward)과 에러 페이지는 원래 요청에서 이미 검사했으므로 통과
				.dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
				.requestMatchers("/member/memberList", "/record/modify", "/record/register", "/record/listForAdmin",
						"/adminBoardModify", "/adminBoardRegister").hasRole("ADMIN")
				.requestMatchers("/member/myInfo", "/watched/*", "/watching/*", "/wishes/*").authenticated()
				//나머지는 기존처럼 열어두고 컨트롤러의 @PreAuthorize 로 제어
				.anyRequest().permitAll())
			.formLogin(form -> form
				.loginPage("/customLogin")
				.loginProcessingUrl("/login"))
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
		return http.build();
	}
}
