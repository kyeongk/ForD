package com.forD;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

//DB 없이 확인할 수 있는 접근 권한 규칙 테스트
@SpringBootTest
@AutoConfigureMockMvc
class SecurityRulesTests {

	@Autowired
	private MockMvc mvc;

	@Test
	void anonymousIsSentToLoginPage() throws Exception {
		mvc.perform(get("/watched/list")).andExpect(redirectedUrl("/customLogin"));
		mvc.perform(get("/record/register")).andExpect(redirectedUrl("/customLogin"));
	}

	@Test
	void normalUserCannotOpenAdminPages() throws Exception {
		mvc.perform(get("/member/memberList").with(user("user1").roles("USER")))
				.andExpect(redirectedUrl("/accessError"));
		mvc.perform(get("/adminBoardRegister").with(user("user1").roles("USER")))
				.andExpect(redirectedUrl("/accessError"));
	}

	@Test
	void dramaAdminActionsNeedAdminRole() throws Exception {
		//URL 규칙에 없어도 컨트롤러에서 막혀야 하는 관리자 기능
		mvc.perform(post("/record/removeAll").with(csrf()).param("dramaArr", "1"))
				.andExpect(redirectedUrl("/customLogin"));
		mvc.perform(post("/record/removeAll").with(user("user1").roles("USER")).with(csrf()).param("dramaArr", "1"))
				.andExpect(redirectedUrl("/accessError"));
		for (String path : new String[] { "/record/listForAdmin", "/record/record/listForAdmin" }) {
			mvc.perform(get(path).with(user("user1").roles("USER")))
					.andExpect(result -> org.junit.jupiter.api.Assertions.assertNotEquals(200, result.getResponse().getStatus(), path));
		}
	}

	@Test
	void everythingNotListedAsPublicNeedsLogin() throws Exception {
		for (String path : new String[] { "/mySchedule", "/download?fileName=a.txt", "/epireview/pages/1/1/user1",
				"/getAttachList?adminId=1", "/record/getAttachList?id=1", "/no/such/page" }) {
			mvc.perform(get(path)).andExpect(redirectedUrl("/customLogin"));
		}
	}

	@Test
	void socialLoginIsOffWithoutProviderKeys() throws Exception {
		//키가 없으면 소셜 로그인 주소는 다른 보호된 주소와 똑같이 로그인 화면으로 간다
		mvc.perform(get("/oauth2/authorization/google")).andExpect(redirectedUrl("/customLogin"));
		mvc.perform(get("/customLogin")).andExpect(
				org.springframework.test.web.servlet.result.MockMvcResultMatchers.model().attribute("socialProviders", java.util.List.of()));
	}

	@Test
	void mailFeaturesAreOffWithoutAMailAccount() throws Exception {
		//메일 계정이 없으면 비밀번호 찾기 화면은 로그인 화면으로 돌려보내고, 인증번호도 보내지 않는다
		mvc.perform(get("/member/findPw")).andExpect(redirectedUrl("/customLogin"));
		mvc.perform(post("/member/findPw/send").with(csrf()).param("userid", "drama01").param("userEmail", "a@example.com"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string("off"));
		mvc.perform(get("/member/signUp")).andExpect(
				org.springframework.test.web.servlet.result.MockMvcResultMatchers.model().attribute("mailEnabled", false));
	}

	@Test
	void emailCodeEndpointsRejectBadInputAndNeedCsrf() throws Exception {
		mvc.perform(post("/member/email/send").with(csrf()).param("userEmail", "not-an-email"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string("invalid"));
		mvc.perform(post("/member/email/send").param("userEmail", "a@example.com"))
				.andExpect(redirectedUrl("/accessError"));
		mvc.perform(post("/member/findPw/reset").with(csrf()).param("userid", "drama01").param("userEmail", "a@example.com")
				.param("code", "123456").param("userpw", "weak"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string("invalid"));
		//내 이메일 인증은 로그인이 필요하다
		mvc.perform(post("/member/email/sendMine").with(csrf())).andExpect(redirectedUrl("/customLogin"));
	}

	@Test
	void publicPagesStayOpen() throws Exception {
		mvc.perform(get("/customLogin")).andExpect(status().isOk());
		mvc.perform(get("/member/signUp")).andExpect(status().isOk());
		mvc.perform(get("/accessError")).andExpect(status().isOk());
		mvc.perform(get("/resources/js/epiReview.js")).andExpect(status().isOk());
		mvc.perform(get("/display").param("fileName", "none.png")).andExpect(status().isNotFound());
	}

	@Test
	void onlyAdminCanUploadOrDeleteFiles() throws Exception {
		mvc.perform(post("/deleteFile").with(user("user1").roles("USER")).with(csrf())
				.param("fileName", "a.png").param("type", "file")).andExpect(redirectedUrl("/accessError"));
		mvc.perform(post("/uploadAjaxAction").with(user("user1").roles("USER")).with(csrf()))
				.andExpect(redirectedUrl("/accessError"));
		mvc.perform(post("/deleteFile").with(csrf()).param("fileName", "a.png").param("type", "file"))
				.andExpect(redirectedUrl("/customLogin"));
	}

	@Test
	void adminCanOpenAdminPages() throws Exception {
		mvc.perform(get("/record/register").with(user("admin1").roles("ADMIN"))).andExpect(status().isOk());
	}

	@Test
	void postWithoutCsrfTokenIsRejected() throws Exception {
		mvc.perform(post("/member/signUp").param("userid", "x")).andExpect(redirectedUrl("/accessError"));
	}

	@Test
	void uploadFolderCannotBeEscaped() throws Exception {
		mvc.perform(get("/display").param("fileName", "../../../../Windows/win.ini"))
				.andExpect(status().isNotFound());
		mvc.perform(post("/deleteFile").with(user("admin1").roles("ADMIN")).with(csrf())
				.param("fileName", "..\\..\\x.txt").param("type", "file")).andExpect(status().isNotFound());
		//"s_" 를 지우면 "../" 가 되는 경로로 원본 삭제 로직을 속이는 시도
		mvc.perform(post("/deleteFile").with(user("admin1").roles("ADMIN")).with(csrf())
				.param("fileName", ".s_./.s_./x.txt").param("type", "image")).andExpect(status().isNotFound());
		//원본 이름이 ".." 이 되는 경우
		mvc.perform(post("/deleteFile").with(user("admin1").roles("ADMIN")).with(csrf())
				.param("fileName", "s_..").param("type", "image")).andExpect(status().isNotFound());
	}

	@Test
	void likingAReviewNeedsLogin() throws Exception {
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/epireview/like/1").with(csrf()))
				.andExpect(redirectedUrl("/customLogin"));
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/epireview/like/1").with(csrf()))
				.andExpect(redirectedUrl("/customLogin"));
	}
}
