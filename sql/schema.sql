-- For D 테이블 생성
-- 사용법: MySQL 에서 ford 데이터베이스를 만든 뒤 이 파일을 실행한다.
--   create database ford default character set utf8mb4;
--   use ford;
-- 한글이 깨지지 않도록, 이 파일을 실행하는 접속의 문자 집합을 맞춘다
set names utf8mb4;

create table all_drama_tbl(
	id int auto_increment primary key,
    title varchar(50) NOT NULL,
    broadcastingName varchar(20) NOT NULL,
    startDate datetime,
    endDate datetime,
    state varchar(10) NOT NULL,
    posterUrl varchar(200),
    avgScore double default 0 NOT NULL,
    totalEpisode int,
    viewCount int default 0 NOT NULL,
    dayOfWeek varchar(30)
);
create table watched_drama_tbl(
	id int auto_increment primary key,
    all_drama_id int NOT NULL,
    watchedStartDate datetime,
    watchedEndDate datetime,
    watchedRegDate datetime default now() NOT NULL,
    avgScore double NOT NULL, -- 별 반 개(0.5) 단위
    totalReview varchar(1000),
    modifyDate datetime,
    userid varchar(50) NOT NULL
);
create table wishes_drama_tbl(
	id int auto_increment primary key,
    all_drama_id int NOT NULL,
    wishesRegDate datetime default now() NOT NULL,
    userid varchar(50) NOT NULL
);
create table watching_drama_tbl(
	id int auto_increment primary key,
    all_drama_id int NOT NULL,
    watchingRegDate datetime default now() NOT NULL,
    watchedEpiNumber int default 0,
    replayCount int default 0,
    userid varchar(50) NOT NULL
);
create table epi_review_tbl(
	id int auto_increment primary key,
    viewState varchar(10),
    all_drama_id int NOT NULL,
    score double NOT NULL, -- 별 반 개(0.5) 단위
    epiReview varchar(1000),
    epiNumber int NOT NULL,
    watchedDate datetime,
    regDate datetime default now() NOT NULL,
    modifyDate datetime,
    userid varchar(50) NOT NULL,
    shared tinyint(1) default 0 NOT NULL,  -- 다른 회원에게 공개할지. 기본은 비공개(나만 보기)
    spoiler tinyint(1) default 0 NOT NULL, -- 스포일러 포함. 공개 목록에서 가려서 보여준다
    key idx_epi_review_shared (all_drama_id, shared)
);
-- 공개된 회차별 리뷰에 눌러준 공감. 한 회원이 리뷰 하나에 한 번만 누를 수 있다
create table epi_review_like_tbl(
	reviewId int NOT NULL,
    userid varchar(50) NOT NULL,
    regDate datetime default now() NOT NULL,
    primary key (reviewId, userid)
);
create table attach_tbl(
	uuid varchar(100) not null,
    uploadPath varchar(200) not null,
    fileName varchar(100) not null,
    fileType char(1) default 'I',
    id int,
    adminId int
);
create table admin_board_tbl(
	id int auto_increment primary key,
    subject varchar(50) NOT NULL,
    content varchar(1000) NOT NULL,
    category varchar(10) NOT NULL,
    imgUrl varchar(100),
    regDate datetime default now() NOT NULL,
    userid varchar(50)
);
create table member_tbl(
	userid varchar(50) primary key,
    userpw varchar(100) NOT NULL,
    uname varchar(20) NOT NULL,
    useremail varchar(100), -- 소셜 로그인 회원은 이메일이 없을 수 있다
    regDate datetime default now() NOT NULL,
    updateDate datetime,
    enabled char(1) default '1',
    -- 가입 경로. 소셜 로그인으로 가입해 비밀번호가 없는 회원만 값이 있다 (google/kakao). 일반 가입은 null
    provider varchar(20),
    -- 이메일이 본인 것으로 확인됐는지 (인증번호 확인, 또는 소셜 제공자가 확인해 준 이메일)
    emailVerified tinyint(1) default 0 NOT NULL
);
-- 이메일로 보낸 인증번호. 이메일과 용도(가입/본인확인/비밀번호 재설정)마다 가장 최근 것 하나만 둔다
create table email_code_tbl(
	email varchar(100) NOT NULL,
    purpose varchar(20) NOT NULL,       -- signup / verify / reset
    codeHash varchar(100) NOT NULL,     -- 인증번호는 그대로 저장하지 않고 해시로 둔다
    expiresAt datetime NOT NULL,
    failures int default 0 NOT NULL,    -- 틀린 횟수
    sentAt datetime NOT NULL,
    primary key (email, purpose)
);
-- 회원에 연결된 소셜 계정. 한 회원이 Google 과 카카오를 모두 연결할 수 있다
create table member_social_tbl(
	provider varchar(20) NOT NULL,      -- google / kakao
    providerId varchar(100) NOT NULL,   -- 그 서비스의 사용자 고유번호
    userid varchar(50) NOT NULL,
    regDate datetime default now() NOT NULL,
    primary key (provider, providerId),
    unique key uk_member_social_user (userid, provider)
);
create table member_auth_tbl(
	userid varchar(50) primary key,
    auth varchar(50) NOT NULL
);
-- Spring Security 로그인 유지(remember-me)용
create table persistent_logins(
	username varchar(64) not null,
    series varchar(64) primary key,
    token varchar(64) not null,
    last_used timestamp not null
);

-- 외래키 설정
alter table watched_drama_tbl add constraint fk_watched_drama_tbl
foreign key (all_drama_id) references all_drama_tbl(id) on delete cascade on update cascade;
alter table epi_review_tbl add constraint fk_epi_review_tbl
foreign key (all_drama_id) references all_drama_tbl(id) on delete cascade on update cascade;
alter table attach_tbl add constraint fk_attach_tbl
foreign key (id) references all_drama_tbl(id) on delete cascade on update cascade;
alter table attach_tbl add constraint fk2_attach_tbl
foreign key (adminId) references admin_board_tbl(id) on delete cascade on update cascade;
alter table wishes_drama_tbl add constraint fk_wishes_drama_tbl
foreign key (all_drama_id) references all_drama_tbl(id) on delete cascade on update cascade;
alter table watching_drama_tbl add constraint fk_watching_drama_tbl
foreign key (all_drama_id) references all_drama_tbl(id) on delete cascade on update cascade;
alter table epi_review_like_tbl add constraint fk_epi_review_like_tbl
foreign key (reviewId) references epi_review_tbl(id) on delete cascade on update cascade;

-- 회원 외래키 설정
alter table watched_drama_tbl add constraint fk_m_watched_drama_tbl
foreign key (userid) references member_tbl(userid) on delete cascade on update cascade;
alter table wishes_drama_tbl add constraint fk_m_wishes_drama_tbl
foreign key (userid) references member_tbl(userid) on delete cascade on update cascade;
alter table watching_drama_tbl add constraint fk_m_watching_drama_tbl
foreign key (userid) references member_tbl(userid) on delete cascade on update cascade;
alter table epi_review_tbl add constraint fk_m_epi_review_tbl
foreign key (userid) references member_tbl(userid) on delete cascade on update cascade;
alter table admin_board_tbl add constraint fk_m_admin_board_tbl
foreign key (userid) references member_tbl(userid) on delete cascade on update cascade;
alter table member_auth_tbl add constraint fk_m_member_auth_tbl
foreign key (userid) references member_tbl(userid) on delete cascade on update cascade;
alter table member_social_tbl add constraint fk_m_member_social_tbl
foreign key (userid) references member_tbl(userid) on delete cascade on update cascade;
alter table epi_review_like_tbl add constraint fk_m_epi_review_like_tbl
foreign key (userid) references member_tbl(userid) on delete cascade on update cascade;
