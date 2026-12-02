package com.forD.controller;

import java.security.Principal;

import com.forD.config.SocialProviders;
import com.forD.domain.MemberVO;
import com.forD.mapper.MemberMapper;
import com.forD.security.domain.CustomUser;
import com.forD.security.social.PendingSocialLink;
import com.forD.security.social.SocialAccountService;
import com.forD.security.social.SocialAccountService.LinkResult;
import com.forD.security.social.SocialAccountService.UnlinkResult;
import com.forD.security.social.SocialLinkSession;
import com.forD.security.social.SocialProfile;
import com.forD.security.social.SocialUserService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.AllArgsConstructor;

//소셜 계정을 기존 회원에 연결하는 두 가지 경로
// (1) 로그인 화면: 소셜 로그인했더니 같은 이메일의 회원이 있을 때 -> 비밀번호 확인 후 연결 (/social/link)
// (2) 마이페이지: 로그인한 회원이 직접 연결/해제 (/member/social/...)
@Controller
@AllArgsConstructor
public class SocialLinkController {
	private SocialLinkSession linkSession;
	private SocialAccountService socialAccounts;
	private MemberMapper memberMapper;
	private SocialProviders providers;
	private SocialUserService socialUsers;

	//-------- (1) 비밀번호 확인 후 연결 --------

	@GetMapping("/social/link")
	public String confirmForm(Model model) {
		PendingSocialLink pending=linkSession.getPending();
		if(pending==null) {
			return "redirect:/customLogin";
		}
		model.addAttribute("providerLabel", SocialProfile.label(pending.provider()));
		model.addAttribute("maskedUserid", mask(pending.userid()));
		return "socialLink";
	}

	@PostMapping("/social/link")
	public String confirm(@RequestParam("password") String password, Model model,
			HttpServletRequest request, HttpServletResponse response) {
		PendingSocialLink pending=linkSession.getPending();
		if(pending==null) {
			return "redirect:/customLogin";
		}
		LinkResult result=socialAccounts.confirmLink(pending, password);
		if(result==LinkResult.LINKED) {
			linkSession.clearPending();
			login(memberMapper.read(pending.userid()), request, response);
			return "redirect:/";
		}
		if(result==LinkResult.CANNOT_LINK) {
			linkSession.clearPending();
			return "redirect:/customLogin?socialError=email";
		}
		//비밀번호가 틀림: 횟수를 세고, 너무 많이 틀리면 처음부터 다시 하게 한다
		PendingSocialLink failed=pending.failedOnce();
		if(failed.hasTooManyFailures()) {
			linkSession.clearPending();
			return "redirect:/customLogin?socialError=fail";
		}
		linkSession.savePending(failed);
		model.addAttribute("providerLabel", SocialProfile.label(pending.provider()));
		model.addAttribute("maskedUserid", mask(pending.userid()));
		model.addAttribute("error", "비밀번호가 일치하지 않습니다.");
		return "socialLink";
	}

	//"기존 계정은 내 것이 아니다": 연결하지 않고, 기다리던 소셜 계정으로 새 회원을 만들어 로그인한다.
	//누군가 내 이메일로 먼저 가입해 둔(인증되지 않은) 계정 때문에 소셜 가입이 막히지 않게 하는 길이다.
	@PostMapping("/social/link/new")
	public String startAsNewMember(HttpServletRequest request, HttpServletResponse response) {
		PendingSocialLink pending=linkSession.getPending();
		if(pending==null) {
			return "redirect:/customLogin";
		}
		linkSession.clearPending();
		login(socialUsers.signUpFromPending(pending), request, response);
		return "redirect:/";
	}

	//비밀번호 확인까지 끝난 회원을 로그인 상태로 만든다(로그인 폼을 다시 거치지 않도록)
	private void login(MemberVO member, HttpServletRequest request, HttpServletResponse response) {
		CustomUser user=new CustomUser(member);
		SecurityContext context=SecurityContextHolder.createEmptyContext();
		context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
		SecurityContextHolder.setContext(context);
		//로그인 전후로 세션 아이디를 바꿔 세션 고정 공격을 막는다
		request.changeSessionId();
		new HttpSessionSecurityContextRepository().saveContext(context, request, response);
	}

	//아이디 앞 두 글자만 보여준다 (예: us*****)
	static String mask(String userid) {
		int shown=Math.min(2, userid.length());
		return userid.substring(0, shown)+"*".repeat(Math.max(3, userid.length()-shown));
	}

	//-------- (2) 마이페이지에서 연결/해제 --------

	//로그인 수단을 늘리거나 줄이는 일이라 "로그인 유지"(remember-me)로 들어온 상태에서는 허용하지 않는다.
	//쿠키만 훔친 사람이 자기 소셜 계정을 붙여 계속 드나드는 것을 막기 위해서이고, 이 경우 다시 로그인하라는 화면으로 간다.

	//연결 시작: 누가 연결하려는지 세션에 적어 두고 제공자 화면으로 보낸다
	@PostMapping("/member/social/link/{provider}")
	@PreAuthorize("isFullyAuthenticated()")
	public String startLink(@PathVariable("provider") String provider, Principal principal) {
		if(!providers.isEnabled(provider)) {
			return "redirect:/member/myInfo?social=fail";
		}
		linkSession.startLink(principal.getName());
		return "redirect:/oauth2/authorization/"+provider;
	}

	@PostMapping("/member/social/unlink/{provider}")
	@PreAuthorize("isFullyAuthenticated()")
	public String unlink(@PathVariable("provider") String provider, Principal principal) {
		UnlinkResult result=socialAccounts.unlink(principal.getName(), provider);
		return "redirect:/member/myInfo?social="+switch(result) {
			case UNLINKED -> "unlinked";
			case LAST_LOGIN_METHOD -> "last";
			case NOT_LINKED -> "fail";
		};
	}
}
