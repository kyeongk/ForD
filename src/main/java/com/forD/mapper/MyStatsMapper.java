package com.forD.mapper;

import java.util.List;

import com.forD.domain.MyStatsDTO;
import org.apache.ibatis.annotations.Param;

//마이페이지의 "나의 시청 기록" 요약에 쓰는 집계
public interface MyStatsMapper {
	public MyStatsDTO getSummary(@Param("userid") String userid);
	public List<MyStatsDTO.ScoreCount> getScoreCounts(@Param("userid") String userid);
	public List<MyStatsDTO.NameCount> getTopBroadcasters(@Param("userid") String userid);
}
