# ForD

Web page where you can record your reviews on each episode of the drama. (2021.04.26~)

**ForD(For Drama)** 는 드라마를 보면서 회차마다 평점과 감상평을 남기고, 내가 본 드라마·보고 있는 드라마·볼 드라마를 한곳에서 관리하는 드라마 기록 사이트입니다.

## 주요 기능

**드라마 둘러보기** (로그인 없이 가능)
- 메인 화면에서 오늘 방영하는 드라마와 방영 예정 드라마 확인
- 전체 드라마 목록, 제목 검색, 제목·방영일 순 정렬
- 드라마 상세 정보(방송사, 방영 기간, 방영 요일, 총 회차, 평균 평점)
- 공지사항, FAQ

**나의 기록** (로그인 필요)
- 드라마를 `시청완료` / `시청중` / `시청예정` 목록에 담아 관리
- 회차별 리뷰: 회차마다 평점, 감상평, 시청 날짜 기록
- 정주행(다시 보기) 기록
- 시청완료한 드라마에 총평과 평점 남기기 → 드라마 평균 평점에 반영

**회원**
- 회원가입(아이디·이메일 중복 확인), 로그인, 로그인 유지
- 내 정보·비밀번호 수정, 회원 탈퇴

**관리자**
- 드라마 등록·수정·삭제, 포스터 이미지 업로드(썸네일 자동 생성)
- 회원 목록 조회, 회원 등급 변경·삭제
- 공지사항·FAQ 작성

**자동 작업**
- 매일 새벽 3시: 첫 방송일이 지난 `방영예정` 드라마를 `방영중`으로 변경
- 매일 새벽 2시: DB에 기록이 없는 업로드 파일 정리

## 기술 스택

| 구분 | 사용 기술 |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1 (Spring MVC, Spring Security) |
| DB | MySQL, MyBatis |
| View | JSP / JSTL, jQuery, Bootstrap |
| Build | Maven (Maven Wrapper 포함) |

## 로컬에서 실행하기

### 1. 준비물
- JDK 21 이상
- MySQL 8 이상

Maven은 따로 설치하지 않아도 됩니다. (`mvnw` 가 알아서 받아옵니다)

### 2. DB 준비
MySQL에 `ford` 데이터베이스를 만들고 [`sql/schema.sql`](sql/schema.sql)을 실행해 테이블을 생성합니다.

```sql
create database ford default character set utf8mb4;
use ford;
source sql/schema.sql;
source sql/sample-data.sql;   -- 선택: 예시 드라마 12편
```

MySQL Workbench를 쓴다면 `ford` 스키마를 선택한 뒤 두 파일을 열어 실행하면 됩니다.

### 3. 환경변수 설정
DB 접속 정보와 업로드 폴더는 환경변수로 넣습니다. 비밀번호를 설정 파일에 적지 않기 위해서입니다.

| 환경변수 | 설명 | 기본값 |
|---|---|---|
| `FORD_DB_URL` | JDBC URL | `jdbc:mysql://localhost:3306/ford?serverTimezone=Asia/Seoul&characterEncoding=UTF-8` |
| `FORD_DB_USERNAME` | DB 계정 | `root` |
| `FORD_DB_PASSWORD` | DB 비밀번호 | (없음) |
| `FORD_UPLOAD_DIR` | 포스터·첨부파일 저장 폴더 | `C:/YKProject/forD/upload` |

기본값과 같은 항목은 생략해도 됩니다.

### 4. 실행

```powershell
# Windows PowerShell
$env:FORD_DB_PASSWORD = "내 DB 비밀번호"
.\mvnw.cmd spring-boot:run
```

```bash
# macOS / Linux
export FORD_DB_PASSWORD="내 DB 비밀번호"
export FORD_UPLOAD_DIR="$HOME/ford-upload"
./mvnw spring-boot:run
```

실행되면 브라우저에서 http://localhost:8080 으로 접속합니다.

### 5. 관리자 계정 만들기
회원가입으로 만든 계정은 일반 회원(`ROLE_USER`)입니다. 관리자 기능을 쓰려면 가입 후 DB에서 권한을 바꿉니다.

```sql
update member_auth_tbl set auth = 'ROLE_ADMIN' where userid = '내 아이디';
```

### 테스트 / 빌드

```powershell
.\mvnw.cmd test       # 테스트 실행
.\mvnw.cmd package    # target/ford-1.0.0-SNAPSHOT.war 생성
```
