package com.forD.domain;

import java.util.Date;

import lombok.Data;

//다른 회원에게 공개된 회차별 리뷰 한 건.
//작성자의 아이디는 내려주지 않고, 닉네임도 첫 글자만 남긴다.
@Data
public class PublicReviewDTO {
	private Long id;
	private int epiNumber;
	private float score;
	private String epiReview;
	private boolean spoiler;
	private Date regDate;
	//작성자 표시용 닉네임 (예: 김**)
	private String writer;
	private int likeCount;
	//보고 있는 회원이 공감을 눌렀는지 (로그인하지 않았으면 항상 false)
	private boolean liked;
	//보고 있는 회원이 쓴 리뷰인지
	private boolean mine;
}
