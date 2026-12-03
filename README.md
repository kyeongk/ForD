# ForD

[![build](https://github.com/kyeongk/ForD/actions/workflows/build.yml/badge.svg)](https://github.com/kyeongk/ForD/actions/workflows/build.yml)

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
- 나의 시청 기록: 마이페이지에서 담은 드라마 수, 회차 리뷰 수, 평균 별점, 받은 공감, 별점 분포, 많이 본 방송사 확인

**모두의 리뷰** (보는 것은 로그인 없이 가능)
- 회차별 리뷰는 기본적으로 나만 보고, 리뷰마다 "다른 회원에게 공개"를 켠 것만 드라마 화면의 '모두의 리뷰'에 나옵니다. 작성자는 닉네임의 첫 글자만 표시됩니다.
- 공감: 다른 회원의 공개 리뷰에 공감을 누르고, 공감순·최신순으로 정렬
- 스포일러 가리기: "스포일러 포함"으로 표시한 리뷰는 흐리게 가려지고, 눌러야 보입니다.
- 회차별 평균 평점 그래프: 회차마다 모든 회원이 준 평점의 평균을 꺾은선으로 보여줍니다. (표로도 볼 수 있음)

**회원**
- 회원가입(아이디·이메일 중복 확인), 로그인, 로그인 유지. 메일 인증을 켠 경우 이메일 중복은 인증을 마친 회원 기준으로 판단(인증하지 않은 계정이 남의 이메일을 선점하지 못함)
- 이메일 인증: 가입할 때 이메일로 받은 인증번호 확인, 기존 회원은 마이페이지에서 인증
- 비밀번호 찾기: 이메일 인증번호로 본인 확인 후 새 비밀번호 설정
- 소셜 로그인: Google, 카카오 (OAuth 2.0)
- 소셜 계정 연결: 기존 계정에 Google·카카오를 연결/해제 (마이페이지, 또는 같은 이메일로 소셜 로그인할 때)
- 내 정보·비밀번호 수정, 회원 탈퇴

**관리자**
- 드라마 등록·수정·삭제, 포스터 이미지 업로드(썸네일 자동 생성)
- 회원 목록 조회, 회원 등급 변경·삭제
- 공지사항·FAQ 작성

**화면**
- 휴대폰 화면(폭 767px 이하)에 맞춘 배치: 머리말, 메인, 드라마 목록·상세, 내 목록, 편성표, 가입·로그인·회원정보, 관리자 화면. 태블릿 폭(768px 이상)에서도 머리말과 메인이 화면 밖으로 넘치지 않음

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
| 실행·검증 | Docker Compose, GitHub Actions (푸시할 때마다 빌드와 테스트) |

## Docker로 한 번에 실행하기

[Docker Desktop](https://www.docker.com/products/docker-desktop/)만 있으면 JDK나 MySQL을 설치하지 않고 실행할 수 있습니다.

```bash
docker compose up --build
```

처음에는 이미지를 빌드하느라 몇 분 걸립니다. 준비되면 http://localhost:8080 으로 접속합니다.

- DB(MySQL 8.4)와 앱이 함께 뜨고, 처음 한 번 테이블 생성과 예시 드라마 12편 입력까지 자동으로 됩니다.
- DB 포트는 밖으로 열지 않고, 앱은 내 컴퓨터(`127.0.0.1`)에서만 접속할 수 있습니다.
- 데이터와 업로드한 포스터는 Docker 볼륨에 남습니다. 끄려면 `docker compose down`, 데이터까지 지우려면 `docker compose down -v` 를 실행합니다.
- 소셜 로그인이나 메일 발송을 켜려면 [`.env.example`](.env.example)을 `.env` 로 복사해 키를 채웁니다. `.env` 는 git에 올라가지 않습니다.

관리자 계정은 회원가입을 한 뒤 DB에 접속해 권한을 바꿉니다. (아래 명령은 PowerShell과 bash 모두에서 그대로 쓸 수 있습니다)

```bash
docker compose exec db sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -uford ford'
```

MySQL 프롬프트가 뜨면 아래 문장을 실행하고 `exit` 로 나옵니다.

```sql
update member_auth_tbl set auth = 'ROLE_ADMIN' where userid = '내 아이디';
```

## 로컬에서 직접 실행하기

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

- **마이페이지에서**: 로그인한 뒤 회원정보 화면의 "소셜 계정 연결"에서 연결하거나 해제합니다. "로그인 유지"로만 들어와 있는 상태에서는 다시 로그인해야 합니다.
- **소셜 로그인할 때**: 소셜 계정의 이메일과 같은 이메일로 가입한 계정이 있으면 아래 규칙에 따라 연결합니다. 연결되면 이후에는 소셜 버튼만으로 로그인됩니다.

이메일이 같다는 이유만으로 합치지는 않습니다. **양쪽 모두 그 이메일의 주인임이 확인됐을 때만** 바로 합칩니다.

| 소셜 계정의 이메일 | 같은 이메일의 기존 계정 | 처리 |
|---|---|---|
| 제공자가 확인해 준 이메일 | 이메일 인증을 마친 계정 | 바로 연결하고 로그인 |
| 제공자가 확인해 준 이메일 | 인증하지 않은 일반 가입 계정 | 그 계정의 비밀번호를 확인한 뒤 연결. 내 계정이 아니라면 연결하지 않고 새 계정으로 시작할 수 있음 |
| 제공자가 확인해 주지 않은 이메일 | 있음 | 연결하지 않음. 기존 방식으로 로그인한 뒤 마이페이지에서 연결하도록 안내 |

이렇게 하는 이유는, 인증되지 않은 계정은 누군가 남의 이메일로 미리 만들어 둔 것일 수 있기 때문입니다. 그런 계정에 자동으로 합치면 그 사람이 계정을 함께 쓰게 됩니다. 비밀번호는 5번 틀리거나 10분이 지나면 처음부터 다시 해야 하고, 소셜 계정이 연결되면 회원의 이메일로 알림을 보냅니다(메일 발송이 켜져 있을 때).

카카오는 이메일 동의항목을 켜고 `KAKAO_SCOPE=profile_nickname,account_email` 로 설정해야 이메일을 받습니다. 설정하지 않으면 카카오 계정은 이메일 없이 가입되며, 마이페이지에서 연결할 수 있습니다.

### 7. 이메일 인증과 비밀번호 찾기 켜기 (선택)
메일 계정을 넣으면 켜집니다. 넣지 않으면 가입할 때 이메일 인증을 요구하지 않고, 비밀번호 찾기 링크도 보이지 않습니다.

| 환경변수 | 설명 | 기본값 |
|---|---|---|
| `MAIL_USERNAME` | 메일 계정 (Gmail 주소) | (없음) |
| `MAIL_PASSWORD` | 메일 계정의 **앱 비밀번호** | (없음) |
| `MAIL_FROM` | 보내는 사람 주소 | `MAIL_USERNAME` 과 같음 |
| `MAIL_HOST`, `MAIL_PORT` | SMTP 서버 | `smtp.gmail.com`, `587` |

**Gmail 앱 비밀번호 만들기**
1. Google 계정에서 2단계 인증을 켭니다.
2. [앱 비밀번호](https://myaccount.google.com/apppasswords)에서 새 비밀번호를 만들어 `MAIL_PASSWORD` 에 넣습니다. (Gmail 로그인 비밀번호로는 보낼 수 없습니다)

**동작**
- 인증번호는 8자리 숫자이고 10분 동안 유효합니다. 한 번 쓰면 다시 쓸 수 없습니다.
- 번호 하나에 5번까지만 시도할 수 있습니다. 시도 횟수는 번호를 비교하기 전에 DB에서 먼저 차감해서, 요청을 동시에 여러 개 보내도 제한을 넘을 수 없습니다.
- 같은 주소로는 1분에 한 번만 보냅니다. 한 곳(IP)에서는 1시간에 발송 10번, 확인 30번까지 허용합니다.
- 여러 번 틀려도 그 이메일을 잠그지는 않습니다. 잠금은 남이 일부러 틀려서 주인의 가입이나 비밀번호 찾기를 막는 데 쓰일 수 있기 때문입니다. 대신 번호를 8자리로 길게 해서, 한 주소에 대해 시도할 수 있는 속도(1분에 5번)로는 맞히기 어렵게 했습니다(1억 가지 중 하루 최대 7,200번).
- 인증번호는 DB에 해시로만 저장합니다.
- 비밀번호 찾기는 아이디와 이메일이 맞을 때만 메일을 보내지만, 화면에는 맞든 틀리든 같은 안내를 보여줍니다. 번호를 확인할 때도 실패 이유(없는 회원, 틀린 번호, 만료)를 구분해 알려주지 않습니다. 가입 여부를 알아내는 데 쓰이지 않게 하기 위해서입니다.
- 인증 표시는 확인된 바로 그 이메일에만 남습니다. 확인하는 사이에 이메일을 바꾸면 인증되지 않습니다.
- 이메일을 바꾸면 인증이 풀리고, 마이페이지에서 다시 인증할 수 있습니다.

일반 Gmail 계정은 하루 발송량에 한도가 있어서 실제 서비스에는 전용 메일 서비스를 쓰는 것이 좋습니다.

### 테스트 / 빌드

```powershell
.\mvnw.cmd test       # 테스트 실행
.\mvnw.cmd package    # target/ford-1.0.0-SNAPSHOT.war 생성
```
