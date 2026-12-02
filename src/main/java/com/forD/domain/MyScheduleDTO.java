package com.forD.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lombok.Getter;

//나의 편성표: 시청중인 드라마를 방영 요일별로 나눈 결과
@Getter
public class MyScheduleDTO {
	//요일 키(mon~sun) 순서. all_drama_tbl.dayOfWeek 에는 이 키들이 "montue" 처럼 이어 붙어 저장된다
	public static final String[] DAY_KEYS= {"mon","tue","wed","thu","fri","sat","sun"};

	//요일 키 -> 그 요일에 방영하는 드라마 (월요일부터 순서대로)
	private final Map<String, List<AllDramaVO>> days=new LinkedHashMap<>();
	//요일이 정해지지 않은 드라마 (방영종료, 상시방영 등 언제든 볼 수 있는 것)
	private final List<AllDramaVO> anytime=new ArrayList<>();

	public MyScheduleDTO(List<AllDramaVO> watchingList) {
		for(String day:DAY_KEYS) {
			days.put(day, new ArrayList<>());
		}
		for(AllDramaVO drama:watchingList) {
			String dayOfWeek=drama.getDayOfWeek();
			boolean onAir="방영중".equals(drama.getState())||"방영예정".equals(drama.getState());
			boolean placed=false;
			if(onAir&&dayOfWeek!=null) {
				for(String day:DAY_KEYS) {
					if(dayOfWeek.contains(day)) {
						days.get(day).add(drama);
						placed=true;
					}
				}
			}
			if(!placed) {
				anytime.add(drama);
			}
		}
	}

	//편성표에 올릴 드라마가 하나도 없는지 (JSP 에서는 ${schedule.nothingToShow}. empty 는 EL 예약어라 쓸 수 없다)
	public boolean isNothingToShow() {
		return anytime.isEmpty()&&days.values().stream().allMatch(List::isEmpty);
	}
}
