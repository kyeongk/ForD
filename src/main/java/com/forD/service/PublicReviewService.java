package com.forD.service;

import java.util.List;

import com.forD.domain.Criteria;
import com.forD.domain.EpisodeScoreDTO;
import com.forD.domain.LikeResultDTO;
import com.forD.domain.PublicReviewPageDTO;
import com.forD.mapper.PublicReviewMapper;

import org.springframework.stereotype.Service;

import lombok.AllArgsConstructor;

//공개된 회차별 리뷰 보기와 공감
@Service
@AllArgsConstructor
public class PublicReviewService {
	public static final int PAGE_SIZE=10;
	public static final String SORT_LIKES="likes";
	public static final String SORT_LATEST="latest";

	private PublicReviewMapper mapper;

	//viewer: 보고 있는 회원 아이디. 로그인하지 않았으면 null
	public PublicReviewPageDTO getPage(Long all_drama_id, int page, String sort, String viewer) {
		Criteria cri=new Criteria(Math.max(page, 1), PAGE_SIZE);
		//정렬 기준은 정해진 두 가지뿐이다. 그 밖의 값은 최신순으로 본다
		boolean byLikes=SORT_LIKES.equals(sort);
		return new PublicReviewPageDTO(mapper.getTotalCount(all_drama_id), mapper.getList(cri, all_drama_id, viewer, byLikes));
	}

	public List<EpisodeScoreDTO> getEpisodeScores(Long all_drama_id) {
		return mapper.getEpisodeScores(all_drama_id);
	}

	//공감을 누르거나(like=true) 취소한다. 공감할 수 없는 리뷰(없음, 비공개, 내 리뷰)면 null
	public LikeResultDTO setLike(Long reviewId, String userid, boolean like) {
		if(like) {
			if(mapper.countLikeable(reviewId, userid)!=1) {
				return null;
			}
			mapper.like(reviewId, userid);
		}else {
			mapper.unlike(reviewId, userid);
		}
		return new LikeResultDTO(mapper.isLiked(reviewId, userid)==1, mapper.countLikes(reviewId));
	}
}
