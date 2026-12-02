# ForD
Web page where you can record your reviews on each episode of the drama.(2021.04.26~ )

## Tech stack
- Java 21, Spring Boot 4.1 (Spring MVC, Spring Security)
- MyBatis, MySQL
- JSP / JSTL, jQuery

## How to run
DB 접속 정보와 업로드 폴더는 환경변수로 넣습니다. (설정 파일에 비밀번호를 적지 않습니다)

| 환경변수 | 설명 | 기본값 |
|---|---|---|
| `FORD_DB_URL` | JDBC URL | `jdbc:mysql://localhost:3306/ford?serverTimezone=Asia/Seoul&characterEncoding=UTF-8` |
| `FORD_DB_USERNAME` | DB 계정 | `root` |
| `FORD_DB_PASSWORD` | DB 비밀번호 | (없음) |
| `FORD_UPLOAD_DIR` | 포스터/첨부파일 저장 폴더 | `C:/YKProject/forD/upload` |

```
# Windows PowerShell
$env:FORD_DB_PASSWORD = "비밀번호"
.\mvnw.cmd spring-boot:run
```

실행 후 http://localhost:8080 으로 접속합니다. Maven을 따로 설치할 필요는 없습니다.

```
# 테스트 + war 빌드 (target/ford-1.0.0-SNAPSHOT.war)
.\mvnw.cmd package
```
