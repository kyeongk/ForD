package com.forD.controller;

import java.security.Principal;
import java.util.List;

import com.forD.domain.EpisodeScoreDTO;
import com.forD.domain.LikeResultDTO;
import com.forD.domain.PublicReviewPageDTO;
import com.forD.service.PublicReviewService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lombok.AllArgsConstructor;

//공개된 회차별 리뷰.
//보는 것(/epireview/public/**)은 로그인 없이도 되고, 공감은 로그인한 회원만 누를 수 있다.
//누가 눌렀는지는 항상 로그인 정보에서 가져온다.
@RequestMapping("/epireview")
@RestController
@AllArgsConstructor
public class PublicReviewController {
	private PublicReviewService service;

	//공개 리뷰 목록. sort=likes(공감순) 또는 latest(최신순)
	@GetMapping(value="/public/{all_drama_id}/{page}", produces=MediaType.APPLICATION_JSON_VALUE)
	public PublicReviewPageDTO list(@PathVariable("all_drama_id") Long all_drama_id, @PathVariable("page") int page,
			@RequestParam(value="sort", defaultValue=PublicReviewService.SORT_LIKES) String sort, Principal principal) {
		return service.getPage(all_drama_id, page, sort, principal==null?null:principal.getName());
	}

	//회차별 평균 평점 (그래프용)
	@GetMapping(value="/public/{all_drama_id}/scores", produces=MediaType.APPLICATION_JSON_VALUE)
	public List<EpisodeScoreDTO> episodeScores(@PathVariable("all_drama_id") Long all_drama_id) {
		return service.getEpisodeScores(all_drama_id);
	}

	@PutMapping(value="/like/{reviewId}", produces=MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<LikeResultDTO> like(@PathVariable("reviewId") Long reviewId, Principal principal) {
		return likeResult(service.setLike(reviewId, principal.getName(), true));
	}

	@DeleteMapping(value="/like/{reviewId}", produces=MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<LikeResultDTO> unlike(@PathVariable("reviewId") Long reviewId, Principal principal) {
		return likeResult(service.setLike(reviewId, principal.getName(), false));
	}

	private ResponseEntity<LikeResultDTO> likeResult(LikeResultDTO result) {
		return result!=null
				?new ResponseEntity<>(result, HttpStatus.OK)
				:new ResponseEntity<>(HttpStatus.NOT_FOUND);
	}
}
