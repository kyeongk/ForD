package com.forD.controller;

import java.security.Principal;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import com.forD.domain.AuthVO;
import com.forD.domain.Criteria;
import com.forD.domain.MemberVO;
import com.forD.domain.PageDTO;
import com.forD.mail.MailService;
import com.forD.security.social.SocialAccountService;
import com.forD.service.MemberService;
import com.forD.service.MyStatsService;
import com.forD.service.SignUpValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.AllArgsConstructor;

@Controller

@RequestMapping("/member/*")
@AllArgsConstructor
public class MemberController {
	private MemberService service;
	@Autowired
	private PasswordEncoder pwdEncoder;
	private SocialAccountService socialAccounts;
	private MailService mailService;
	private MyStatsService myStats;
	//회원가입창으로 이동
	@GetMapping("/signUp")
	public void signUp() {
		
	}
	
	//회원가입처리
	@PostMapping("/signUp")
	public String signUp(MemberVO member, RedirectAttributes rttr, Model model, HttpSession session) {
		//화면의 입력 검사를 거치지 않은 요청도 서버에서 같은 규칙으로 걸러낸다
		String invalid=SignUpValidator.validate(member);
		if(invalid!=null) {
			model.addAttribute("result", invalid);
			return "member/signUp";
		}
		if(service.idDupliChk(member)!=0||service.emailDupliChk(member)!=0) {
			model.addAttribute("result", "아이디와 이메일 중복확인을 해주세요");
			return "member/signUp";
		}
		//메일 발송이 켜져 있으면, 이 세션에서 인증번호 확인을 마친 이메일로만 가입할 수 있다
		boolean verified=member.getUserEmail().equals(session.getAttribute(EmailController.VERIFIED_SIGNUP_EMAIL));
		if(mailService.isEnabled()&&!verified) {
			model.addAttribute("result", "이메일 인증을 완료해주세요.");
			return "member/signUp";
		}
		//요청에 섞여 들어온 값은 쓰지 않고 서버에서 정한다
		member.setEmailVerified(mailService.isEnabled()&&verified);
		member.setProvider(null);
		service.signUp(member);
		session.removeAttribute(EmailController.VERIFIED_SIGNUP_EMAIL);
		rttr.addFlashAttribute("result", member.getUserid());
		return "redirect:/customLogin";
	}
	
	//회원목록보기(관리자만 가능)
	@PreAuthorize("hasRole('ROLE_ADMIN')")
	@GetMapping("/memberList")
	public void list(Criteria cri, Model model) {
		model.addAttribute("list", service.getMemberList(cri));
		int total=service.getTotalMember(cri);
		
		model.addAttribute("pageMaker", new PageDTO(cri,total));
	}
	
	//회원정보보기(관리자와 로그인한 본인만 가능)
	@PostMapping("/myInfo")
	@PreAuthorize("principal.username==#userid || hasRole('ROLE_ADMIN')")
	public void detail(@RequestParam("userid") String userid, Model model, Principal principal) {
		showMyInfo(userid, null, model, principal);
	}

	//내 회원정보(주소로 바로 들어오는 경우). 소셜 계정을 연결/해제한 뒤 결과와 함께 돌아올 때 쓴다
	@GetMapping("/myInfo")
	@PreAuthorize("isAuthenticated()")
	public void myInfo(@RequestParam(value="social", required=false) String social, Model model, Principal principal) {
		showMyInfo(principal.getName(), social, model, principal);
	}

	private void showMyInfo(String userid, String social, Model model, Principal principal) {
		model.addAttribute("member", service.read(userid));
		//소셜 계정 연결은 본인 화면에서만 보여준다(관리자가 다른 회원을 볼 때는 숨김)
		boolean own=userid.equals(principal.getName());
		model.addAttribute("ownInfo", own);
		if(own) {
			model.addAttribute("socialLinks", socialAccounts.linkedProviders(userid));
			model.addAttribute("myStats", myStats.get(userid));
		}
		if(social!=null) {
			model.addAttribute("socialMessage", switch(social) {
				case "linked" -> "소셜 계정이 연결되었습니다.";
				case "unlinked" -> "연결을 해제했습니다.";
				case "last" -> "소셜 로그인으로 가입한 계정은 마지막 연결을 해제할 수 없습니다.";
				case "taken" -> "이미 다른 회원에 연결된 소셜 계정입니다.";
				case "inuse" -> "이미 같은 서비스의 다른 계정이 연결되어 있습니다. 먼저 연결을 해제해주세요.";
				default -> "요청을 처리하지 못했습니다. 다시 시도해주세요.";
			});
		}
	}
	//아이디, 이메일 중복체크
	@ResponseBody
	@PostMapping("/idDupliChk")
	public int idDupliChk(MemberVO member) {
		return service.idDupliChk(member);
	}
	@ResponseBody
	@PostMapping("/emailDupliChk")
	public int emailDupliChk(MemberVO member) {
		return service.emailDupliChk(member);
	}
	//회원탈퇴시 비밀번호 확인
	@ResponseBody
	@PostMapping("/checkPwRemoveMember")
	@PreAuthorize("principal.username==#request.getUserPrincipal().getName()")
	public String checkPwRemoveMember(@RequestBody String paramData,HttpServletRequest request) {
		Principal principal = request.getUserPrincipal();
		
		String inputPw=paramData.trim();
		String id=principal.getName();
		String encodedPw=service.checkPw(id);
		return String.valueOf(pwdEncoder.matches(inputPw,encodedPw));
	}
	
	//사용자가 회원정보 수정함
	@PostMapping("/modifyByUser")
	@PreAuthorize("principal.username==#member.userid")
	public String modifyByUser(MemberVO member,Model model) {
		if(SignUpValidator.isValidName(member.getUname())) {
			service.modifyByUser(member);
			model.addAttribute("modifyResult", "success");
		}else {
			model.addAttribute("modifyResult", "invalid");
		}
		return "forward:/member/myInfo";
	}
	@PostMapping("/modifyPwByUser")
	@PreAuthorize("principal.username==#member.userid")
	public String modifyPwByUser(MemberVO member,Model model) {
		//소셜 로그인 회원이면 바꾸지 않고 false 가 돌아온다
		model.addAttribute("modifyResult", service.modifyPwByUser(member)?"success":"invalid");
		return "forward:/member/myInfo";
	}
	//사용자의 회원탈퇴
	@PostMapping("/removeByUser")
	@PreAuthorize("principal.username==#member.userid")
	public String removeByUser(MemberVO member,RedirectAttributes rttr,HttpServletRequest request) throws ServletException {
		if(service.removeByUser(member)) {
			//세션, remember-me 토큰까지 정리하며 로그아웃
			request.logout();
		}
		return "redirect:/";
	}
	//회원등급수정(여러건)
	@PostMapping("/modify")
	@ResponseBody
	@PreAuthorize("hasRole('ROLE_ADMIN')")
	public String modify(HttpServletRequest request, @ModelAttribute("cri") Criteria cri, RedirectAttributes rttr ) throws Exception{
		try {
			String[] ajaxMsg=request.getParameterValues("useridArr");
			//String auth=request.getParameter("auth");
			String authParam=request.getParameter("auth");
			
			
			for(int i=0;i<ajaxMsg.length;i++) {
				String userid=ajaxMsg[i];
				
				AuthVO auth=new AuthVO();
				auth.setAuth(authParam);
				auth.setUserid(userid);
				//service.modify(auth, userid);
				service.modify(auth);
			}
			
		}catch(Exception e) {
			e.printStackTrace();
		}
		
		rttr.addFlashAttribute("criLink", cri.getListLink());
		return "redirect:/member/memberList";
	}
	
	//회원삭제(여러건,관리자용)
	@PostMapping("/remove")
	@PreAuthorize("hasRole('ROLE_ADMIN')")
	public String remove(HttpServletRequest request, @ModelAttribute("cri") Criteria cri, RedirectAttributes rttr) {
		String[] ajaxMsg=request.getParameterValues("useridArr");
		
		for(int i=0;i<ajaxMsg.length;i++) {
			String userid=ajaxMsg[i];
			
			service.delete(userid);
		}
		rttr.addFlashAttribute("criLink", cri.getListLink());
		return "redirect:/member/memberList"+cri.getListLink();
	}
	

}
