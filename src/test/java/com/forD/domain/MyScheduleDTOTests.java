package com.forD.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class MyScheduleDTOTests {

	private AllDramaVO drama(String title, String state, String dayOfWeek) {
		AllDramaVO vo = new AllDramaVO();
		vo.setTitle(title);
		vo.setState(state);
		vo.setDayOfWeek(dayOfWeek);
		return vo;
	}

	private List<String> titles(List<AllDramaVO> list) {
		return list.stream().map(AllDramaVO::getTitle).toList();
	}

	@Test
	void onAirDramaIsPlacedOnEveryDayItAirs() {
		MyScheduleDTO schedule = new MyScheduleDTO(List.of(drama("월화극", "방영중", "montue")));

		assertEquals(List.of("월화극"), titles(schedule.getDays().get("mon")));
		assertEquals(List.of("월화극"), titles(schedule.getDays().get("tue")));
		assertTrue(schedule.getDays().get("wed").isEmpty());
		assertTrue(schedule.getAnytime().isEmpty());
	}

	@Test
	void daysAreOrderedFromMondayToSunday() {
		MyScheduleDTO schedule = new MyScheduleDTO(List.of());

		assertEquals(List.of("mon", "tue", "wed", "thu", "fri", "sat", "sun"),
				List.copyOf(schedule.getDays().keySet()));
	}

	@Test
	void upcomingDramaIsAlsoOnTheWeeklySchedule() {
		MyScheduleDTO schedule = new MyScheduleDTO(List.of(drama("토요극", "방영예정", "sat")));

		assertEquals(List.of("토요극"), titles(schedule.getDays().get("sat")));
	}

	@Test
	void finishedOrDaylessDramaGoesToAnytime() {
		MyScheduleDTO schedule = new MyScheduleDTO(List.of(
				drama("종영작", "방영종료", "wedthu"),
				drama("OTT 작품", "상시방영중", null),
				drama("요일 미정", "방영중", "")));

		assertEquals(List.of("종영작", "OTT 작품", "요일 미정"), titles(schedule.getAnytime()));
		assertTrue(schedule.getDays().values().stream().allMatch(List::isEmpty));
	}

	@Test
	void emptyOnlyWhenThereIsNothingToShow() {
		assertTrue(new MyScheduleDTO(List.of()).isNothingToShow());
		assertFalse(new MyScheduleDTO(List.of(drama("종영작", "방영종료", null))).isNothingToShow());
		assertFalse(new MyScheduleDTO(List.of(drama("월화극", "방영중", "mon"))).isNothingToShow());
	}
}
