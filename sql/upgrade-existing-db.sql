-- 이미 만들어 둔 DB 를 최신 schema.sql 과 같게 맞추는 변경문.
-- 새로 만드는 DB 는 schema.sql 만 실행하면 되고, 이 파일은 필요 없다.

-- 1) 별점을 반 개(0.5) 단위로 저장
alter table epi_review_tbl modify score double not null;
alter table watched_drama_tbl modify avgScore double not null;

-- 2) 소셜 로그인(Google, Kakao)
--    소셜 회원은 이메일이 없을 수 있고, 어느 서비스의 어떤 사용자인지 기록한다
alter table member_tbl modify useremail varchar(100);
alter table member_tbl add provider varchar(20);
alter table member_tbl add providerId varchar(100);
alter table member_tbl add unique key uk_member_social (provider, providerId);
