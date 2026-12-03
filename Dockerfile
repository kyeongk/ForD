# 1단계: 빌드 (테스트는 CI 에서 돌리므로 여기서는 건너뛴다)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /build
COPY mvnw pom.xml ./
COPY .mvn .mvn
# 의존성만 먼저 받아 두면, 소스만 바뀌었을 때 이 단계는 캐시에서 재사용된다
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q dependency:go-offline
COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q -DskipTests package \
	&& cp target/ford-*.war /build/ford.war

# 2단계: 실행. JSP 를 쓰기 때문에 jar 가 아니라 실행 가능한 war 로 띄운다
FROM eclipse-temurin:21-jre
ENV TZ=Asia/Seoul \
	FORD_UPLOAD_DIR=/data/upload
# root 가 아닌 전용 계정으로 실행한다
RUN useradd --system --create-home --uid 10001 ford \
	&& mkdir -p /data/upload \
	&& chown -R ford:ford /data
USER ford
WORKDIR /home/ford
COPY --from=build /build/ford.war ford.war
VOLUME /data/upload
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "ford.war"]
