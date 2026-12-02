package com.forD.service;

import java.util.List;

import com.forD.domain.AllDramaVO;
import com.forD.domain.BoardAttachVO;
import com.forD.domain.Criteria;
import com.forD.domain.MyScheduleDTO;

public interface AllDramaService {
	public List<AllDramaVO> getList(Criteria cri);
	public int getTotalCount(Criteria cri);
	
	public List<AllDramaVO> getListByUserid(Criteria cri,String userid);
	public int getTotalCountByUserid(Criteria cri,String userid);
	
	public void insert(AllDramaVO allDrama);
	public AllDramaVO detail(Long id);
	public List<BoardAttachVO> getAttachList(Long id);
	public boolean modify (AllDramaVO allDrama);
	public boolean remove(Long id);
	public boolean removeAll(Long id);
	public int checkAllDramaList(AllDramaVO allDrama);
	public List<AllDramaVO> getSearchList(Criteria cri);
	
	public List<AllDramaVO> getOnAirList(String dayOfWeek);
	public List<AllDramaVO> getExpectedList();
	public List<AllDramaVO> getWatchingList(String userid);
	//나의 편성표(시청중인 드라마를 요일별로)
	public MyScheduleDTO getMySchedule(String userid);
	
	//오늘 요일 리턴
	public String getTodayOfWeek();

}
