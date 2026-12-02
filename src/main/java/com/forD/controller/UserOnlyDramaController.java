package com.forD.controller;

import java.security.Principal;

import com.forD.domain.Criteria;
import com.forD.domain.PageDTO;
import com.forD.domain.WatchedDramaVO;
import com.forD.domain.WatchingDramaVO;
import com.forD.domain.WishesDramaVO;
import com.forD.service.AllDramaService;
import com.forD.service.WatchedDramaService;
import com.forD.service.WatchingDramaService;
import com.forD.service.WishesDramaService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.AllArgsConstructor;

//로그인한 사용자의 시청완료/시청중/시청예정 기록.
//누구의 기록인지는 화면에서 넘어온 userid 가 아니라 항상 로그인한 사용자(principal)로 정한다.
@Controller
@AllArgsConstructor
public class UserOnlyDramaController {
	private WatchingDramaService watchingService;
	private WishesDramaService wishesService;
	private WatchedDramaService watchedService;
	private AllDramaService allService;

	@GetMapping("/watched/list")
	@PreAuthorize("isAuthenticated()")
	public void list(Criteria cri, Model model,Principal principal) {
		cri.setUserid(principal.getName());
		int total=watchedService.getTotalCount(cri);
		cri.setAmount(33);
		model.addAttribute("pageMaker", new PageDTO(cri,total));
		model.addAttribute("list", watchedService.getList(cri));
	}

	@GetMapping("/watching/list")
	@PreAuthorize("isAuthenticated()")
	public void watchingList(Criteria cri,Model model,Principal principal) {
		cri.setUserid(principal.getName());
		int total=watchingService.getTotalCount(cri);
		cri.setAmount(33);
		model.addAttribute("pageMaker", new PageDTO(cri,total));
		model.addAttribute("list", watchingService.getList(cri));
	}

	@GetMapping("/wishes/list")
	@PreAuthorize("isAuthenticated()")
	public void wishesList(Criteria cri,Model model,Principal principal) {
		cri.setUserid(principal.getName());
		int total=wishesService.getTotalCount(cri);
		cri.setAmount(33);
		model.addAttribute("pageMaker", new PageDTO(cri,total));
		model.addAttribute("list", wishesService.getList(cri));
	}


	//record-get 페이지에서 '시청완료'목록으로 인서트
	@PostMapping("/watched/register")
	@PreAuthorize("isAuthenticated()")
	public String insert(WatchedDramaVO watchedDrama, @ModelAttribute("cri") Criteria cri,Principal principal) {
		watchedDrama.setUserid(principal.getName());
		watchedService.insert(watchedDrama);
		watchedService.modifyAvgScore(watchedDrama.getAll_drama_id());
		watchedService.modifyViewCount(watchedDrama.getAll_drama_id());
		return "redirect:/record/get"+cri.getListLink()+"&all_drama_id="+watchedDrama.getAll_drama_id();
	}

	//record-get 페이지에서 '시청중'으로 인서트
	@PostMapping("/watching/register")
	@PreAuthorize("isAuthenticated()")
	public String insert(WatchingDramaVO watchingDrama, @ModelAttribute("cri") Criteria cri,Principal principal) {
		watchingDrama.setUserid(principal.getName());
		watchingService.insert(watchingDrama);
		return "redirect:/record/get"+cri.getListLink()+"&all_drama_id="+watchingDrama.getAll_drama_id();
	}

	//record-get 페이지에서 '시청예정'으로 인서트
	@PostMapping("/wishes/register")
	@PreAuthorize("isAuthenticated()")
	public String insert(WishesDramaVO wishesDrama, @ModelAttribute("cri") Criteria cri,Principal principal) {
		wishesDrama.setUserid(principal.getName());
		wishesService.insert(wishesDrama);
		return "redirect:/record/get"+cri.getListLink()+"&all_drama_id="+wishesDrama.getAll_drama_id();
	}


	//record-list 페이지에서 평점과 함께 '시청완료'목록으로 인서트
	@PostMapping("/watched/registerRecord")
	@PreAuthorize("isAuthenticated()")
	public String insertRecord(WatchedDramaVO watchedDrama, @ModelAttribute("cri") Criteria cri,Principal principal) {
		watchedDrama.setUserid(principal.getName());
		watchedService.insert(watchedDrama);
		//해당 드라마의 평균 평점 업데이트
		watchedService.modifyAvgScore(watchedDrama.getAll_drama_id());
		//해당 드라마의 시청완료 수 업데이트
		watchedService.modifyViewCount(watchedDrama.getAll_drama_id());
		return "redirect:/record/list"+cri.getListLink();
	}

	//record-list 페이지에서 '시청중'으로 인서트
	@PostMapping("/watching/registerRecord")
	@PreAuthorize("isAuthenticated()")
	public String insertRecord(WatchingDramaVO watchingDrama, @ModelAttribute("cri") Criteria cri,Principal principal) {
		watchingDrama.setUserid(principal.getName());
		watchingService.insert(watchingDrama);
		return "redirect:/record/list"+cri.getListLink();
	}

	//record-list 페이지에서 '시청예정'으로 인서트
	@PostMapping("/wishes/registerRecord")
	@PreAuthorize("isAuthenticated()")
	public String insertRecord(WishesDramaVO wishesDrama, @ModelAttribute("cri") Criteria cri,Principal principal) {
		wishesDrama.setUserid(principal.getName());
		wishesService.insert(wishesDrama);
		return "redirect:/record/list"+cri.getListLink();
	}

	//record-get페이지 (로그인하지 않아도 볼 수 있음)
	@GetMapping("/record/get")
	public void detail(@RequestParam("all_drama_id") Long all_drama_id,@ModelAttribute("cri") Criteria cri, Model model,Principal principal) {
		String userid=principal!=null?principal.getName():"";
		model.addAttribute("checkWatchedTable", watchedService.checkWatchedTable(all_drama_id,userid));
		model.addAttribute("checkWatchingTable", watchingService.checkWatchingTable(all_drama_id,userid));
		model.addAttribute("checkWishesTable", wishesService.checkWishesTable(all_drama_id,userid));
		model.addAttribute("board", allService.detail(all_drama_id));
		model.addAttribute("watchedBoard", watchedService.detail(all_drama_id,userid));
		model.addAttribute("watchingBoard", watchingService.detail(all_drama_id,userid));
		model.addAttribute("wishesBoard", wishesService.detail(all_drama_id,userid));
	}



	//'시청완료'에서 삭제
	@PostMapping("/watched/remove")
	@PreAuthorize("isAuthenticated()")
	public String removeWatched(@RequestParam("all_drama_id") Long all_drama_id, @ModelAttribute("cri") Criteria cri, RedirectAttributes rttr,Principal principal) {
		if(watchedService.remove(all_drama_id,principal.getName())) {
			rttr.addFlashAttribute("result", "success");
		}
		watchedService.modifyAvgScore(all_drama_id);
		watchedService.modifyViewCount(all_drama_id);
		return "redirect:/record/get"+cri.getListLink()+"&all_drama_id="+all_drama_id;
	}

	//'시청중'에서 삭제
	@PostMapping("/watching/remove")
	@PreAuthorize("isAuthenticated()")
	public String removeWatching(@RequestParam("all_drama_id") Long all_drama_id,@ModelAttribute("cri") Criteria cri, RedirectAttributes rttr,Principal principal) {
		if(watchingService.remove(all_drama_id,principal.getName())) {
			rttr.addFlashAttribute("result", "success");
		}
		return "redirect:/record/get"+cri.getListLink()+"&all_drama_id="+all_drama_id;
	}

	//'시청예정'에서 삭제
	@PostMapping("/wishes/remove")
	@PreAuthorize("isAuthenticated()")
	public String removeWishes(@RequestParam("all_drama_id") Long all_drama_id,@ModelAttribute("cri") Criteria cri, RedirectAttributes rttr,Principal principal) {
		if(wishesService.remove(all_drama_id,principal.getName())) {
			rttr.addFlashAttribute("result", "success");
		}
		return "redirect:/record/get"+cri.getListLink()+"&all_drama_id="+all_drama_id;
	}

	//시청완료 평점 수정
	@PostMapping("/watched/modify")
	@PreAuthorize("isAuthenticated()")
	public String modify(WatchedDramaVO watchedDrama, @ModelAttribute("cri") Criteria cri, RedirectAttributes rttr,Principal principal) {
		watchedDrama.setUserid(principal.getName());
		if(watchedService.modify(watchedDrama)) {
			rttr.addFlashAttribute("result", "success");
		}
		watchedService.modifyAvgScore(watchedDrama.getAll_drama_id());
		return "redirect:/record/get"+cri.getListLink()+"&all_drama_id="+watchedDrama.getAll_drama_id();
	}


	//나의 편성표: 시청중인 드라마를 방영 요일별로 보여준다
	@GetMapping("/mySchedule")
	@PreAuthorize("isAuthenticated()")
	public void mySchedule(Model model,Principal principal) {
		model.addAttribute("schedule", allService.getMySchedule(principal.getName()));
		model.addAttribute("todayOfWeek", allService.getTodayOfWeek());
	}


}
