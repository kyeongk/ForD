-- 이미 만들어 둔 DB 를 최신 schema.sql 과 같게 맞추는 변경문.
-- 새로 만드는 DB 는 schema.sql 만 실행하면 되고, 이 파일은 필요 없다.

-- 1) 별점을 반 개(0.5) 단위로 저장
alter table epi_review_tbl modify score double not null;
alter table watched_drama_tbl modify avgScore double not null;

-- 2) 소셜 로그인(Google, Kakao)
--    소셜로 가입한 회원은 이메일이 없을 수 있고, 가입 경로를 기록한다
alter table member_tbl modify useremail varchar(100);
alter table member_tbl add provider varchar(20);
--    회원에 연결된 소셜 계정
create table member_social_tbl(
	provider varchar(20) NOT NULL,
    providerId varchar(100) NOT NULL,
    userid varchar(50) NOT NULL,
    regDate datetime default now() NOT NULL,
    primary key (provider, providerId),
    unique key uk_member_social_user (userid, provider)
);
alter table member_social_tbl add constraint fk_m_member_social_tbl
foreign key (userid) references member_tbl(userid) on delete cascade on update cascade;
