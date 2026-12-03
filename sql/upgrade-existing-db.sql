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

-- 3) 이메일 인증
--    기존 회원은 모두 "미인증"으로 시작하고, 마이페이지에서 인증할 수 있다
alter table member_tbl add emailVerified tinyint(1) default 0 NOT NULL;
create table email_code_tbl(
	email varchar(100) NOT NULL,
    purpose varchar(20) NOT NULL,
    codeHash varchar(100) NOT NULL,
    expiresAt datetime NOT NULL,
    failures int default 0 NOT NULL,
    sentAt datetime NOT NULL,
    primary key (email, purpose)
);

-- 4) 리뷰 공개, 스포일러 표시, 공감
--    기존 리뷰는 모두 비공개로 남는다. 공개는 작성자가 리뷰마다 직접 켠다
alter table epi_review_tbl add shared tinyint(1) default 0 NOT NULL;
alter table epi_review_tbl add spoiler tinyint(1) default 0 NOT NULL;
alter table epi_review_tbl add key idx_epi_review_shared (all_drama_id, shared);
create table epi_review_like_tbl(
	reviewId int NOT NULL,
    userid varchar(50) NOT NULL,
    regDate datetime default now() NOT NULL,
    primary key (reviewId, userid)
);
alter table epi_review_like_tbl add constraint fk_epi_review_like_tbl
foreign key (reviewId) references epi_review_tbl(id) on delete cascade on update cascade;
alter table epi_review_like_tbl add constraint fk_m_epi_review_like_tbl
foreign key (userid) references member_tbl(userid) on delete cascade on update cascade;
