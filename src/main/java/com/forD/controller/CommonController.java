package com.forD.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CommonController {

	@GetMapping("/accessError")
	public void accessDenied(Authentication auth, Model model) {
		model.addAttribute("msg", "Access Denied");
	}

	@GetMapping("/customLogin")
	public void loginInput(String error, String socialError, String logout, Model model) {
		if(error != null) {
			model.addAttribute("error", "아이디와 비밀번호를 확인해주세요.");
		}
		//소셜 로그인 실패 (SecurityConfig 의 실패 핸들러가 붙여 보낸다)
		if("email".equals(socialError)) {
			model.addAttribute("error", "같은 이메일로 가입된 계정이 있습니다. 기존 방식으로 로그인한 뒤 마이페이지에서 소셜 계정을 연결해주세요.");
		}else if(socialError != null) {
			model.addAttribute("error", "소셜 로그인에 실패했습니다. 다시 시도해주세요.");
		}
		if(logout != null) {
			model.addAttribute("logout", "Logout!!");
		}
	}

	@GetMapping("/customLogout")
	public void logoutGET() {
	}
}
