package com.forD.mapper;

import java.util.List;

import com.forD.domain.Criteria;
import com.forD.domain.EpisodeScoreDTO;
import com.forD.domain.PublicReviewDTO;
import org.apache.ibatis.annotations.Param;

//공개된 회차별 리뷰, 공감, 회차별 평균 평점
public interface PublicReviewMapper {
	//공개된 리뷰 목록. viewer 는 보고 있는 회원(로그인하지 않았으면 null), byLikes 가 true 면 공감순
	public List<PublicReviewDTO> getList(@Param("cri") Criteria cri, @Param("all_drama_id") Long all_drama_id,
			@Param("viewer") String viewer, @Param("byLikes") boolean byLikes);
	public int getTotalCount(@Param("all_drama_id") Long all_drama_id);
	public List<EpisodeScoreDTO> getEpisodeScores(@Param("all_drama_id") Long all_drama_id);

	//공감할 수 있는 리뷰인지: 공개돼 있고 내 리뷰가 아니어야 한다. 맞으면 1
	public int countLikeable(@Param("reviewId") Long reviewId, @Param("userid") String userid);
	//공감 추가. 공개된 남의 리뷰일 때만 들어가고, 이미 눌렀으면 그대로 둔다
	public int like(@Param("reviewId") Long reviewId, @Param("userid") String userid);
	public int unlike(@Param("reviewId") Long reviewId, @Param("userid") String userid);
	public int countLikes(@Param("reviewId") Long reviewId);
	public int isLiked(@Param("reviewId") Long reviewId, @Param("userid") String userid);
}
