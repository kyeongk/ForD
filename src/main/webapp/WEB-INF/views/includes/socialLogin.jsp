<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%-- 소셜 로그인 버튼. 키가 설정된 제공자만 보인다(${socialProviders}). 로그인/회원가입 화면에서 include 한다 --%>
<c:if test="${not empty socialProviders }">
<div class='socialLoginDiv'>
	<p class='socialLoginText'><span>또는</span></p>
	<c:forEach items="${socialProviders }" var="provider">
		<c:if test="${provider eq 'google' }">
			<a class='btn btn-lg btn-block socialBtn socialGoogle' href='/oauth2/authorization/google'><i class="fab fa-google"></i> Google로 계속하기</a>
		</c:if>
		<c:if test="${provider eq 'kakao' }">
			<a class='btn btn-lg btn-block socialBtn socialKakao' href='/oauth2/authorization/kakao'><i class="fas fa-comment"></i> 카카오로 계속하기</a>
		</c:if>
	</c:forEach>
</div>
</c:if>
