package com.forD.service;

import com.forD.domain.MyStatsDTO;
import com.forD.mapper.MyStatsMapper;

import org.springframework.stereotype.Service;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class MyStatsService {
	private MyStatsMapper mapper;

	public MyStatsDTO get(String userid) {
		MyStatsDTO stats=mapper.getSummary(userid);
		stats.fillScoreBars(mapper.getScoreCounts(userid));
		stats.setTopBroadcasters(mapper.getTopBroadcasters(userid));
		return stats;
	}
}
