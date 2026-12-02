<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/fmt" prefix="fmt" %>
<%@ taglib uri="http://www.springframework.org/security/tags" prefix="sec" %>
<%@include file="../includes/header.jsp" %>
<%-- 비밀번호 찾기: (1) 아이디와 이메일 입력 -> 인증번호 메일 (2) 인증번호와 새 비밀번호 입력 --%>
<div class="row">
    <div class="col-md-4 col-md-offset-4">
    	<h1 class="loginTitle">비밀번호 찾기</h1>
        <div class="panel panel-default">
            <div class="panel-body">
            	<p class='socialLinkGuide'>가입할 때 쓴 아이디와 이메일을 입력하면, 이메일로 인증번호를 보내드립니다.</p>
                <div class="form-group">
                    <input class="form-control loginInput" placeholder="ID" id='findPwUserid' type="text" autofocus>
                </div>
                <div class="form-group">
                    <input class="form-control loginInput" placeholder="Email" id='findPwEmail' type="text">
                </div>
                <button type="button" class="btn btn-lg btn-block loginSubmitBtn" id='findPwSendBtn'>인증번호 받기</button>
                <p class="help-block" id='findPwSendMsg'></p>

                <div id='findPwResetDiv' style='display:none'>
                	<hr>
	                <div class="form-group">
	                    <input class="form-control loginInput" placeholder="인증번호 6자리" id='findPwCode' type="text" maxlength="6" autocomplete="off">
	                </div>
	                <div class="form-group">
	                    <input class="form-control loginInput" placeholder="새 비밀번호" id='findPwNew' type="password">
	                    <p class="help-block">8~16자 사이의 소문자와 숫자, 특수문자를 모두 입력해주세요.</p>
	                </div>
	                <div class="form-group">
	                    <input class="form-control loginInput" placeholder="새 비밀번호 확인" id='findPwNewCheck' type="password">
	                </div>
	                <button type="button" class="btn btn-lg btn-block loginSubmitBtn" id='findPwResetBtn'>비밀번호 변경</button>
	                <p class="help-block socialLinkError" id='findPwResetMsg'></p>
                </div>
                <p class='socialLinkGuide socialLinkSub'><a href="/customLogin">로그인 화면으로 돌아가기</a></p>
            </div>
        </div>
    </div>
</div>
<%@include file="../includes/footer.jsp" %>
<script>
$(document).ready(function(){
	var csrfHeaderName="${_csrf.headerName}";
	var csrfTokenValue="${_csrf.token}";
	$(document).ajaxSend(function(e,xhr,options){
		xhr.setRequestHeader(csrfHeaderName,csrfTokenValue);
	});
	var pwC=/^(?=.*[a-z])(?=.*[0-9])(?=.*[#?!@$%^&-_]).{8,16}$/;

	$("#findPwSendBtn").on("click",function(){
		var userid=$("#findPwUserid").val().trim();
		var userEmail=$("#findPwEmail").val().trim();
		if(userid==""||userEmail==""){
			alert("아이디와 이메일을 입력해주세요.");
			return;
		}
		$.post("/member/findPw/send",{userid:userid,userEmail:userEmail},function(result){
			if(result=="sent"){
				//아이디와 이메일이 맞는지는 알려주지 않는다(맞을 때만 실제로 발송된다)
				$("#findPwSendMsg").html("입력한 정보가 가입 정보와 일치하면 인증번호를 보냈습니다. 메일함을 확인해주세요.");
				$("#findPwResetDiv").show();
				$("#findPwCode").focus();
			}else if(result=="limit"){
				$("#findPwSendMsg").html("요청이 너무 많습니다. 잠시 후 다시 시도해주세요.");
			}else{
				$("#findPwSendMsg").html("지금은 메일을 보낼 수 없습니다.");
			}
		});
	});

	$("#findPwResetBtn").on("click",function(){
		var userpw=$("#findPwNew").val();
		if(!pwC.test(userpw)){
			$("#findPwResetMsg").html("새 비밀번호는 8~16자 사이의 소문자와 숫자, 특수문자를 모두 입력해주세요.");
			return;
		}
		if(userpw!=$("#findPwNewCheck").val()){
			$("#findPwResetMsg").html("새 비밀번호가 서로 다릅니다.");
			return;
		}
		$.post("/member/findPw/reset",{
			userid:$("#findPwUserid").val().trim(),
			userEmail:$("#findPwEmail").val().trim(),
			code:$("#findPwCode").val().trim(),
			userpw:userpw
		},function(result){
			if(result=="ok"){
				alert("비밀번호가 변경되었습니다. 새 비밀번호로 로그인해주세요.");
				self.location="/customLogin";
			}else if(result=="invalid"){
				$("#findPwResetMsg").html("새 비밀번호를 형식에 맞게 입력해주세요.");
			}else if(result=="limit"){
				$("#findPwResetMsg").html("요청이 너무 많습니다. 잠시 후 다시 시도해주세요.");
			}else{
				//틀린 번호, 만료, 시도 횟수 초과를 구분해 알려주지 않는다
				$("#findPwResetMsg").html("인증번호가 일치하지 않거나 만료되었습니다. 여러 번 틀렸다면 30분 뒤에 다시 받아주세요.");
			}
		});
	});
});
</script>
