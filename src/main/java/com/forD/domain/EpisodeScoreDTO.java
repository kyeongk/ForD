package com.forD.domain;

import lombok.Data;

//한 회차에 매겨진 평점의 평균 (모든 회원의 회차별 리뷰 기준)
@Data
public class EpisodeScoreDTO {
	private int epiNumber;
	private double avgScore;
	private int reviewCount;
}
