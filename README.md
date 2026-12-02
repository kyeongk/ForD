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

- 나의 편성표: 시청중인 드라마를 방영 요일별로 보기

**회원**
- 회원가입(아이디·이메일 중복 확인), 로그인, 로그인 유지
- 소셜 로그인: Google, 카카오 (OAuth 2.0)
- 소셜 계정 연결: 기존 계정에 Google·카카오를 연결/해제 (마이페이지, 또는 같은 이메일로 소셜 로그인 시 비밀번호 확인 후 연결)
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
| Framework | Spring Boot 4.1 (Spring MVC, Spring Security, OAuth2 Client) |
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

예전 버전의 스키마로 이미 만들어 둔 DB가 있다면, 새로 만드는 대신 [`sql/upgrade-existing-db.sql`](sql/upgrade-existing-db.sql)을 실행해 최신 구조로 맞춥니다.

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

### 6. 소셜 로그인 켜기 (선택)
아래 환경변수를 넣지 않으면 소셜 로그인 버튼이 보이지 않고, 아이디·비밀번호 로그인만으로 동작합니다. 클라이언트 ID와 시크릿을 **둘 다** 넣은 서비스만 켜집니다.

| 환경변수 | 설명 |
|---|---|
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Google OAuth 클라이언트 |
| `KAKAO_CLIENT_ID`, `KAKAO_CLIENT_SECRET` | 카카오 REST API 키와 Client Secret |
| `KAKAO_SCOPE` | 카카오에 요청할 동의항목. 기본값 `profile_nickname` |

**Google** — [Google Cloud Console](https://console.cloud.google.com/) > API 및 서비스 > 사용자 인증 정보
1. OAuth 동의 화면을 구성합니다. (테스트 단계에서는 로그인할 Google 계정을 테스트 사용자로 추가)
2. "OAuth 클라이언트 ID"를 "웹 애플리케이션" 유형으로 만듭니다.
3. 승인된 리디렉션 URI에 `http://localhost:8080/login/oauth2/code/google` 을 추가합니다.

**카카오** — [Kakao Developers](https://developers.kakao.com/) > 내 애플리케이션
1. 애플리케이션을 만들고 "카카오 로그인"을 활성화합니다.
2. Redirect URI에 `http://localhost:8080/login/oauth2/code/kakao` 를 등록합니다.
3. 동의항목에서 "닉네임"을 켭니다.
4. 보안 메뉴에서 Client Secret을 발급하고 "사용함"으로 설정합니다.
5. 앱 키의 "REST API 키"가 `KAKAO_CLIENT_ID` 입니다.

소셜 로그인으로 처음 들어오면 `google_고유번호` / `kakao_고유번호` 형태의 아이디로 자동 가입됩니다.

**기존 계정과 연결하기**

- **마이페이지에서**: 로그인한 뒤 회원정보 화면의 "소셜 계정 연결"에서 연결하거나 해제합니다.
- **소셜 로그인할 때**: 소셜 계정의 이메일과 같은 이메일로 가입한 계정이 있으면, 그 계정의 비밀번호를 한 번 확인한 뒤 연결합니다. 이후에는 소셜 버튼만으로 로그인됩니다.

이메일이 같다는 이유만으로 자동으로 합치지는 않습니다. 이 사이트는 가입할 때 이메일 소유를 확인하지 않기 때문에, 자동으로 합치면 남의 이메일로 미리 가입해 둔 사람이 그 계정을 함께 쓰게 될 수 있습니다. 그래서 다음 조건을 둡니다.

- 제공자가 "본인 확인된 이메일"이라고 알려준 경우에만 연결을 제안합니다.
- 연결하려면 기존 계정의 비밀번호를 알아야 합니다. 5번 틀리면 처음부터 다시 해야 합니다.
- 그 밖의 경우(확인되지 않은 이메일, 소셜로 가입한 계정과 이메일이 같은 경우 등)에는 기존 방식으로 로그인한 뒤 마이페이지에서 연결하도록 안내합니다.

카카오는 이메일 동의항목을 켜고 `KAKAO_SCOPE=profile_nickname,account_email` 로 설정해야 이메일을 받습니다. 설정하지 않으면 카카오 계정은 이메일 없이 가입되며, 마이페이지에서 연결할 수 있습니다.

### 테스트 / 빌드

```powershell
.\mvnw.cmd test       # 테스트 실행
.\mvnw.cmd package    # target/ford-1.0.0-SNAPSHOT.war 생성
```
