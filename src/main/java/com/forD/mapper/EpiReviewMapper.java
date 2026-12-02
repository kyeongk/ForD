package com.forD.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import com.forD.domain.Criteria;
import com.forD.domain.EpiReviewVO;

public interface EpiReviewMapper {
	public List<EpiReviewVO> getList(@Param("cri") Criteria cri, @Param("all_drama_id") Long all_drama_id,@Param("userid") String userid);
	public int getTotalCount(@Param("all_drama_id") Long all_drama_id, @Param("userid") String userid);
	public int insert(EpiReviewVO epiReview);
	public int modifyScore(EpiReviewVO epiReview);
	public int modify(EpiReviewVO epiReview);
	public EpiReviewVO detail(@Param("id") Long id, @Param("userid") String userid);
	public int remove(@Param("id") Long id, @Param("userid") String userid);
	public int modifyViewState(EpiReviewVO epiReview);
	public int modifyViewStateAll(EpiReviewVO epiReview);
	public int removeAll(@Param("all_drama_id") Long all_drama_id, @Param("userid") String userid);
	
	

}
