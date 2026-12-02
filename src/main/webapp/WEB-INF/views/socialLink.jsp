<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/fmt" prefix="fmt" %>
<%@ taglib uri="http://www.springframework.org/security/tags" prefix="sec" %>
<%@include file="includes/header.jsp" %>
<%-- 소셜 로그인했더니 같은 이메일의 기존 회원이 있을 때: 그 회원 본인인지 비밀번호로 확인하고 연결한다 --%>
<div class="row">
    <div class="col-md-4 col-md-offset-4">
    	<h1 class="loginTitle">계정 연결</h1>
        <div class="panel panel-default">
            <div class="panel-body">
            	<p class='socialLinkGuide'>
            		<c:out value="${providerLabel }"/> 계정의 이메일로 이미 가입된 계정이 있습니다.<br>
            		<strong><c:out value="${maskedUserid }"/></strong> 의 비밀번호를 입력하면 두 계정을 연결합니다.
            	</p>
                <form role="form" action="/social/link" method='post' class='socialLinkForm'>
                    <fieldset>
                        <div class="form-group">
                            <input class="form-control loginInput" placeholder="기존 계정의 비밀번호" name="password" type="password" autofocus>
                        	<p class="help-block socialLinkError"><c:out value="${error }"/></p>
                        </div>
                        <input type="hidden" name="${_csrf.parameterName }" value="${_csrf.token }">
                        <button type="submit" class="btn btn-lg btn-block loginSubmitBtn">연결하고 로그인</button>
                    </fieldset>
                </form>
                <p class='socialLinkGuide socialLinkSub'>
                	한 번 연결하면 다음부터는 <c:out value="${providerLabel }"/> 버튼만으로 로그인할 수 있습니다.
                </p>
                <%-- 기존 계정이 내 것이 아닌 경우(누군가 내 이메일로 가입해 둔 경우 등) --%>
                <form action="/social/link/new" method='post' class='socialLinkNewForm'>
                	<input type="hidden" name="${_csrf.parameterName }" value="${_csrf.token }">
                	<p class='socialLinkGuide socialLinkSub'>
                		위 계정을 만든 적이 없나요?
                		<button type="submit" class="btn btn-link socialLinkNewBtn">연결하지 않고 새 계정으로 시작</button>
                	</p>
                </form>
                <p class='socialLinkGuide socialLinkSub'><a href="/customLogin">로그인 화면으로 돌아가기</a></p>
            </div>
        </div>
    </div>
</div>
<%@include file="includes/footer.jsp" %>
