package com.forD.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.forD.domain.MyStatsDTO.ScoreBar;
import com.forD.domain.MyStatsDTO.ScoreCount;

import org.junit.jupiter.api.Test;

class MyStatsDTOTests {

	private ScoreCount count(double score, int count) {
		ScoreCount each = new ScoreCount();
		each.setScore(score);
		each.setCount(count);
		return each;
	}

	@Test
	void scoreBarsAlwaysCoverTenHalfStarSteps() {
		MyStatsDTO stats = new MyStatsDTO();
		stats.fillScoreBars(List.of(count(4.5, 2)));

		List<ScoreBar> bars = stats.getScoreBars();
		assertEquals(10, bars.size());
		assertEquals(List.of("0.5", "1", "1.5", "2", "2.5", "3", "3.5", "4", "4.5", "5"),
				bars.stream().map(ScoreBar::label).toList());
		assertEquals(2, bars.get(8).count());
		assertEquals(0, bars.get(0).count());
	}

	@Test
	void tallestBarIsFullHeightAndOthersAreProportional() {
		MyStatsDTO stats = new MyStatsDTO();
		stats.fillScoreBars(List.of(count(5, 8), count(3, 4), count(0.5, 0)));

		List<ScoreBar> bars = stats.getScoreBars();
		assertEquals(100, bars.get(9).heightPercent());
		assertTrue(bars.get(9).top());
		assertEquals(50, bars.get(5).heightPercent());
		assertFalse(bars.get(5).top());
		assertEquals(0, bars.get(0).heightPercent());
	}

	@Test
	void aSingleReviewAmongManyStillShowsAsAThinBar() {
		MyStatsDTO stats = new MyStatsDTO();
		stats.fillScoreBars(List.of(count(5, 200), count(1, 1)));

		assertEquals(4, stats.getScoreBars().get(1).heightPercent());
	}

	@Test
	void noReviewsMeansNoBarHeightsAndNoTopBar() {
		MyStatsDTO stats = new MyStatsDTO();
		stats.fillScoreBars(List.of());

		assertTrue(stats.getScoreBars().stream().allMatch(bar -> bar.heightPercent() == 0 && !bar.top()));
		assertTrue(stats.isNothingToShow());
	}

	@Test
	void scoresOutsideTheScaleAreIgnored() {
		MyStatsDTO stats = new MyStatsDTO();
		stats.fillScoreBars(List.of(count(0, 3), count(7, 3), count(2, 1)));

		assertEquals(1, stats.getScoreBars().stream().mapToInt(ScoreBar::count).sum());
	}

	@Test
	void anyRecordMeansThereIsSomethingToShow() {
		MyStatsDTO stats = new MyStatsDTO();
		stats.setWishesCount(1);

		assertFalse(stats.isNothingToShow());
	}
}
