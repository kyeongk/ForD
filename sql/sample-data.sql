-- 임시 데이터 넣기(all_drama_tbl) : 선택 사항
-- 포스터 이미지는 포함되어 있지 않으므로, 관리자 계정으로 드라마 수정 화면에서 올린다.
-- 한글이 깨지지 않도록, 이 파일을 실행하는 접속의 문자 집합을 맞춘다
set names utf8mb4;
insert into all_drama_tbl(title,broadcastingName,startDate,endDate,state,totalEpisode)
values('괴물', 'JTBC', 20210219, 20210410, '방영종료', 16);
insert into all_drama_tbl(title,broadcastingName,startDate,endDate,state,totalEpisode)
values('나빌레라', 'tvN', 20210322, 20210427, '방영종료', 12);
insert into all_drama_tbl(title,broadcastingName,startDate,endDate,state,totalEpisode)
values('시지프스', 'JTBC', 20210217, 20210408, '방영종료', 16);
insert into all_drama_tbl(title,broadcastingName,startDate,endDate,state,totalEpisode)
values('어느 날 우리 집 현관으로 멸망이 들어왔다', 'tvN', 20210510, null, '방영중', 16);
insert into all_drama_tbl(title,broadcastingName,startDate,endDate,state,totalEpisode)
values('마우스', 'tvN', 20210303, 20210519, '방영종료', 20);
insert into all_drama_tbl(title,broadcastingName,startDate,endDate,state,totalEpisode)
values('빈센조', 'tvN', 20210220, 20210502, '방영종료', 20);
insert into all_drama_tbl(title,broadcastingName,startDate,endDate,state,totalEpisode)
values('루카:더 비기닝', 'tvN', 20210201, 20210309, '방영종료', 12);
insert into all_drama_tbl(title,broadcastingName,startDate,endDate,state,totalEpisode)
values('런 온', 'JTBC', 20201216, 20210204, '방영종료', 16);
insert into all_drama_tbl(title,broadcastingName,startDate,endDate,state,totalEpisode)
values('경이로운 소문', 'OCN', 20201128, 20210124, '방영종료', 16);
insert into all_drama_tbl(title,broadcastingName,startDate,endDate,state,totalEpisode)
values('스위트 홈', 'NETFLIX', 20201218, null, '방영종료', 10);
insert into all_drama_tbl(title,broadcastingName,startDate,endDate,state,totalEpisode)
values('스타트업', 'tvN', 20201017, 20201206, '방영종료', 16);
insert into all_drama_tbl(title,broadcastingName,startDate,endDate,state,totalEpisode)
values('구미호뎐', 'tvN', 20201007, 20201203, '방영종료', 16);
