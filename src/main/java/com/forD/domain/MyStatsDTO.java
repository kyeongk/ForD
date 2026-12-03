package com.forD.domain;

import java.util.ArrayList;
import java.util.List;

import lombok.Data;

//마이페이지의 "나의 시청 기록" 요약
@Data
public class MyStatsDTO {
	private int watchedCount;   //시청완료 드라마 수
	private int watchingCount;  //시청중
	private int wishesCount;    //시청예정
	private int reviewCount;    //회차별 리뷰 수
	private Double avgScore;    //회차별 리뷰 평균 평점. 리뷰가 없으면 null
	private int receivedLikes;  //공개한 리뷰가 받은 공감 수

	//별점 분포 (0.5 ~ 5.0, 반 개 단위 10칸)
	private List<ScoreBar> scoreBars = new ArrayList<>();
	//가장 많이 본 방송사 (시청완료 + 시청중 기준, 최대 3곳)
	private List<NameCount> topBroadcasters = new ArrayList<>();

	//별점 하나와 그 별점을 준 리뷰 수
	@Data
	public static class ScoreCount {
		private double score;
		private int count;
	}

	@Data
	public static class NameCount {
		private String name;
		private int count;
	}

	//별점 분포 그래프의 막대 하나
	public record ScoreBar(String label, int count, int heightPercent, boolean top) {
	}

	//DB 에서 읽은 별점별 개수를 0.5 ~ 5.0 의 10칸으로 채운다. 가장 많은 칸의 높이가 100% 가 된다
	public void fillScoreBars(List<ScoreCount> counts) {
		int[] perStep = new int[10];
		for (ScoreCount each : counts) {
			int step = (int) Math.round(each.getScore() * 2) - 1;
			if (step >= 0 && step < perStep.length) {
				perStep[step] += each.getCount();
			}
		}
		int max = 0;
		for (int count : perStep) {
			max = Math.max(max, count);
		}
		scoreBars = new ArrayList<>();
		for (int step = 0; step < perStep.length; step++) {
			int count = perStep[step];
			//리뷰가 하나라도 있는 칸은 너무 낮아 보이지 않게 최소 높이를 준다
			int height = max == 0 || count == 0 ? 0 : Math.max(4, Math.round(count * 100f / max));
			String label = step % 2 == 1 ? String.valueOf((step + 1) / 2) : (step / 2) + ".5";
			scoreBars.add(new ScoreBar(label, count, height, max > 0 && count == max));
		}
	}

	//보여줄 기록이 하나도 없는지 ("empty" 는 EL 예약어라 이름을 피했다)
	public boolean isNothingToShow() {
		return watchedCount == 0 && watchingCount == 0 && wishesCount == 0 && reviewCount == 0;
	}
}
