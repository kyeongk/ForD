<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/fmt" prefix="fmt" %>
<%@ taglib uri="http://www.springframework.org/security/tags" prefix="sec" %>
<%@include file="../includes/header.jsp" %>

<div class="row">
    <div class="col-md-4 col-md-offset-4">
    	<h1 class="loginTitle">회원정보</h1>
        <div class="panel panel-default">
            
                <form role="form" action="/member/modifyByUser" method="POST" class='myInfoForm'>
	            	<input type="hidden" name="${_csrf.parameterName }" value="${_csrf.token }">
	            	<div class="table-responsive table-bordered">
                   		<table class="table myInfoTable">
                   			<tr>
                   				<td>아이디</td>
                   				<td><input class="form-control joinInput" name='userid' placeholder="ID" readonly value='<c:out value="${member.userid }"/>'></td>
                   				<td></td>
                   			</tr>
                   			<tr>
                   				<td>닉네임</td>
                   				<td>
	                   				<input class="form-control joinInput" name='uname' placeholder="Name" value='<c:out value="${member.uname }"/>' data-id='Y'>
	                   				<p class="help-block" id='namecheck'></p>
                   				</td>
                   				<td></td>
                   			</tr>
                   			<%-- 소셜 로그인 회원: 비밀번호가 없으므로 로그인 방식만 보여주고, 이메일은 제공자가 준 값을 그대로 둔다 --%>
                   			<c:if test="${member.social }">
                   			<tr>
                   				<td>로그인 방식</td>
                   				<td><input class="form-control joinInput" readonly value='${member.provider eq "kakao" ? "카카오" : "Google" } 계정으로 로그인'></td>
                   				<td></td>
                   			</tr>
                   			<tr>
                   				<td>이메일</td>
                   				<td><input class="form-control joinInput" type='text' name='userEmail' placeholder="제공받은 이메일 없음" readonly value='<c:out value="${member.userEmail }"/>'></td>
                   				<td></td>
                   			</tr>
                   			</c:if>
                   			<c:if test="${!member.social }">
                   			<tr>
                   				<td>비밀번호</td>
                   				<td>
	                  				<input class="form-control joinInput" type='password' name='userpw' placeholder="Password" data-id='N'>
	                  				<p class="help-block" id='pwcheck'></p>
                   				</td>
                   				<td></td>
                   			</tr>
                   			<tr>
                   				<td>비밀번호 확인</td>
                   				<td>
	                   				<input class="form-control joinInput" type='password' id='pwcheckInput' placeholder="Password Check" data-id='N'>
	                   				<p class="help-block" id='pwcheckcheck'></p>
	                   			</td>
                   				<td><button class="btn myInfoBtn" id='modifyPwBtn'>변경하기</button></td>
                   			</tr>
                   			<tr>
                   				<td>이메일</td>
                   				<td>
	                   				<input class="form-control joinInput" type='text' name='userEmail' placeholder="Email" value='<c:out value="${member.userEmail }"/>' data-id='Y'>
	                   				<p class="help-block" id='emailcheck'></p>
                   				</td>
                   				<td><button class="btn myInfoBtn" value='Y' id='emailDupliBtn'>중복확인</button></td>
                   			<%-- 이메일 인증 상태: 메일 발송이 켜져 있고 본인 화면일 때만 보인다 --%>
                   			<c:if test="${mailEnabled and ownInfo }">
                   			</tr>
                   			<tr>
                   				<td>이메일 인증</td>
                   				<c:if test="${member.emailVerified }">
                   				<td><span class='emailVerifiedText'><i class="fas fa-check-circle"></i> 인증 완료</span></td>
                   				<td></td>
                   				</c:if>
                   				<c:if test="${!member.emailVerified }">
                   				<td>
                   					<input class="form-control joinInput" type='text' id='emailCodeInput' placeholder="인증번호 8자리" maxlength="8" autocomplete="off">
                   					<p class="help-block" id='emailcodecheck'>아직 인증되지 않은 이메일입니다.</p>
                   				</td>
                   				<td><button class="btn myInfoBtn" id='emailCodeSendBtn'>인증번호 받기</button> <button class="btn myInfoBtn" id='emailCodeCheckBtn'>확인</button></td>
                   				</c:if>
                   			</c:if>
                   			</tr>
                   			</c:if>
                   			<tr>
                   				<td></td>
                   				<td class='myInfoBtnTd'>
	                   				<button class="btn myInfoBtn" id='memberModifyBtn'>회원 수정</button>
	                   				<button class="btn myInfoRemoveBtn" id='memberRemoveBtn'>회원 탈퇴</button>
                   				</td>
                   				<td></td>
                   			</tr>
                   		</table>
                   	</div>
	            </form>

	            <%-- 소셜 계정 연결: 본인 화면이고, 켜져 있는 제공자가 있을 때만 보인다 --%>
	            <c:if test="${ownInfo and not empty socialProviders }">
	            <div class='socialAccountDiv'>
	            	<h4 class='socialAccountTitle'>소셜 계정 연결</h4>
	            	<c:forEach items="${socialProviders }" var="provider">
	            	<c:set var="providerLabel" value="${provider eq 'kakao' ? '카카오' : 'Google' }"/>
	            	<div class='socialAccountRow'>
	            		<span class='socialAccountName'>
	            			<i class="${provider eq 'kakao' ? 'fas fa-comment' : 'fab fa-google' }"></i> ${providerLabel }
	            		</span>
	            		<c:choose>
	            			<c:when test="${socialLinks.contains(provider) }">
	            				<span class='socialAccountState linked'>연결됨</span>
	            				<form action="/member/social/unlink/${provider }" method="post" class='socialAccountForm'>
	            					<input type="hidden" name="${_csrf.parameterName }" value="${_csrf.token }">
	            					<button type="submit" class="btn myInfoBtn socialUnlinkBtn" data-label="${providerLabel }">연결 해제</button>
	            				</form>
	            			</c:when>
	            			<c:otherwise>
	            				<span class='socialAccountState'>연결 안 됨</span>
	            				<form action="/member/social/link/${provider }" method="post" class='socialAccountForm'>
	            					<input type="hidden" name="${_csrf.parameterName }" value="${_csrf.token }">
	            					<button type="submit" class="btn myInfoBtn">연결하기</button>
	            				</form>
	            			</c:otherwise>
	            		</c:choose>
	            	</div>
	            	</c:forEach>
	            	<p class='socialAccountHelp'>연결해 두면 해당 서비스 버튼만으로 이 계정에 로그인할 수 있습니다.</p>
	            </div>
	            </c:if>

        </div>
        <%-- 나의 시청 기록 요약: 본인 화면에서만 보인다 --%>
        <c:if test="${ownInfo and not empty myStats }">
        <div class="panel panel-default myStatsPanel">
        	<h4 class='myStatsTitle'>나의 시청 기록</h4>
        	<div class='myStatsTiles'>
        		<a class='myStatsTile' href='/watched/list'><span class='myStatsValue'>${myStats.watchedCount }</span><span class='myStatsLabel'>시청완료</span></a>
        		<a class='myStatsTile' href='/watching/list'><span class='myStatsValue'>${myStats.watchingCount }</span><span class='myStatsLabel'>시청중</span></a>
        		<a class='myStatsTile' href='/wishes/list'><span class='myStatsValue'>${myStats.wishesCount }</span><span class='myStatsLabel'>시청예정</span></a>
        		<div class='myStatsTile'><span class='myStatsValue'>${myStats.reviewCount }</span><span class='myStatsLabel'>회차 리뷰</span></div>
        		<div class='myStatsTile'><span class='myStatsValue'><c:choose><c:when test="${myStats.avgScore != null }">${myStats.avgScore }</c:when><c:otherwise>-</c:otherwise></c:choose></span><span class='myStatsLabel'>평균 별점</span></div>
        		<div class='myStatsTile'><span class='myStatsValue'>${myStats.receivedLikes }</span><span class='myStatsLabel'>받은 공감</span></div>
        	</div>
        	<c:choose>
        	<c:when test="${myStats.nothingToShow }">
        		<p class='myStatsEmpty'>아직 기록이 없습니다. 드라마를 담고 회차별 리뷰를 남겨보세요.</p>
        	</c:when>
        	<c:otherwise>
        	<c:if test="${myStats.reviewCount > 0 }">
        	<h5 class='myStatsSubTitle'>내가 준 별점 분포 <span class='headerNote'>회차 리뷰 수</span></h5>
        	<div class='scoreBars'>
        		<c:forEach items="${myStats.scoreBars }" var="bar">
        		<div class='scoreBarSlot' tabindex='0' title='별점 ${bar.label() } : ${bar.count() }개' aria-label='별점 ${bar.label() } : ${bar.count() }개'>
        			<span class='scoreBarValue'><c:if test="${bar.top() }">${bar.count() }</c:if></span>
        			<span class='scoreBarTrack'><span class='scoreBar' style='height:${bar.heightPercent() }%'></span></span>
        			<span class='scoreBarLabel'>${bar.label() }</span>
        		</div>
        		</c:forEach>
        	</div>
        	</c:if>
        	<c:if test="${not empty myStats.topBroadcasters }">
        	<h5 class='myStatsSubTitle'>많이 본 방송사</h5>
        	<ol class='myStatsRank'>
        		<c:forEach items="${myStats.topBroadcasters }" var="each">
        		<li><c:out value="${each.name }"/> <span>${each.count }편</span></li>
        		</c:forEach>
        	</ol>
        	</c:if>
        	</c:otherwise>
        	</c:choose>
        </div>
        </c:if>
    </div>
</div>
      
<%@include file="../includes/footer.jsp" %>
<script>
$(document).ready(function(e){
	var csrfHeaderName="${_csrf.headerName}";
	var csrfTokenValue="${_csrf.token}";
	//Ajax spring security header...
	$(document).ajaxSend(function(e,xhr,options){
		xhr.setRequestHeader(csrfHeaderName,csrfTokenValue);
	});
	var formObj=$(".myInfoForm");
	var originalUserEmail='<c:out value="${member.userEmail }"/>';
	var modifyResult='<c:out value="${modifyResult }"/>';
	//내 이메일 인증: 저장된 이메일로 인증번호를 받고 확인한다(이메일을 바꿨다면 먼저 회원 수정을 해야 한다)
	$("#emailCodeSendBtn").on("click",function(e){
		e.preventDefault();
		$.post("/member/email/sendMine",function(result){
			if(result=="sent"){
				$("#emailcodecheck").html("저장된 이메일로 인증번호를 보냈습니다. 10분 안에 입력해주세요.");
				$("#emailCodeInput").focus();
			}else if(result=="wait"){
				$("#emailcodecheck").html("방금 보냈습니다. 1분 뒤에 다시 받을 수 있습니다.");
			}else if(result=="limit"){
				$("#emailcodecheck").html("요청이 너무 많습니다. 잠시 후 다시 시도해주세요.");
			}else{
				$("#emailcodecheck").html("메일을 보내지 못했습니다.");
			}
		});
	});
	$("#emailCodeCheckBtn").on("click",function(e){
		e.preventDefault();
		$.post("/member/email/checkMine",{code:$("#emailCodeInput").val()},function(result){
			if(result=="ok"){
				alert("이메일 인증이 완료되었습니다.");
				self.location="/member/myInfo";
			}else if(result=="wrong"){
				$("#emailcodecheck").html("인증번호가 일치하지 않습니다.");
			}else{
				$("#emailcodecheck").html("인증번호가 만료되었거나 여러 번 틀렸습니다. 다시 받아주세요.");
			}
		});
	});
	//소셜 계정 연결/해제 결과 안내
	var socialMessage='<c:out value="${socialMessage }"/>';
	if(socialMessage.length>0){
		alert(socialMessage);
	}
	$(".socialUnlinkBtn").on("click",function(e){
		if(!confirm($(this).data("label")+" 계정 연결을 해제하시겠습니까?")){
			e.preventDefault();
		}
	});
	//소셜 로그인 회원은 비밀번호가 없어서 비밀번호 확인 없이 닉네임만 수정한다
	var isSocial=${member.social ? 'true' : 'false'};
	$("#memberModifyBtn").on("click",function(e){
		e.preventDefault();
		if(isSocial){
			if($("input[name='uname']").attr("data-id")=="Y"){
				$(".myInfoForm").submit();
			}else{
				alert("닉네임은 1~10자 사이의 한글, 영문, 숫자로 입력해주세요.");
			}
			return;
		}
		var userpw=$("input[name='userpw']").data("id");
		var pwcheckInput=$("#pwcheckInput").data("id");
		var userEmail=$("input[name='userEmail']").data("id");
		var uname=$("input[name='uname']").data("id");
		var emailDupli=$("#emailDupliBtn").val();
		var inputPw=$("input[name='userpw']").val();
		if(userpw=="Y"&&pwcheckInput=="Y"&&userEmail=="Y"&&uname=="Y"&&emailDupli=="Y"){
			$.ajax({
				url:"/member/checkPwRemoveMember",
				type:"post",
				contentType:"text/html; charset=utf-8;",
				data:inputPw,
				success:function(data){
					if(data=="true"){
						$(".myInfoForm").submit();
					}else if(data=="false"){
						alert("비밀번호가 일치하지 않습니다.");
					}
				}
			});
		}else{
			alert("회원정보를 정확하게 입력해주세요.");
		}
	});
	if(modifyResult=='success'){
		alert("변경되었습니다.");
		$(".myPageForm").submit();
	}else if(modifyResult=='invalid'){
		alert("입력한 내용을 확인해주세요. 변경되지 않았습니다.");
	}
	//비밀번호만 변경
	$("#modifyPwBtn").on("click",function(e){
		e.preventDefault();
		var userpw=$("input[name='userpw']").data("id");
		var pwcheckInput=$("#pwcheckInput").data("id");
		if(userpw=="Y"&&pwcheckInput=="Y"){
			formObj.attr("action","/member/modifyPwByUser").submit();
		}else{
			alert("비밀번호 양식에 맞게 입력해주세요.");
		}
	});
	//회원탈퇴
	$("#memberRemoveBtn").on("click",function(e){
		e.preventDefault();
		if(isSocial){
			if(confirm("탈퇴시 작성된 리뷰가 모두 삭제됩니다. 계속하시겠습니까?")){
				$(".myInfoForm").attr("action","/member/removeByUser").submit();
			}
			return;
		}
		var userpw=$("input[name='userpw']").data("id");
		var pwcheckInput=$("#pwcheckInput").data("id");
		var inputPw=$("input[name='userpw']").val();
		if(userpw=="Y"&&pwcheckInput=="Y"){
			$.ajax({
				url:"/member/checkPwRemoveMember",
				type:"post",
				contentType:"text/html; charset=utf-8;",
				data:inputPw,
				success:function(data){
					if(data=="true"){
						var chk=confirm("탈퇴시 작성된 리뷰가 모두 삭제됩니다. 계속하시겠습니까?");
						if(chk==true){
							$(".myInfoForm").attr("action","/member/removeByUser");
							$(".myInfoForm").submit();
						}else{
							return;
						}
					}else if(data=="false"){
						alert("비밀번호를 정확히 입력해야 탈퇴가 가능합니다.");
					}
				}
			});
		}else{
			alert("비밀번호 양식에 맞게 입력해주세요.");
		}
	});
	
	
	var empC=/\s/g;
	
	var pwC=/^(?=.*[a-z])(?=.*[0-9])(?=.*[#?!@$%^&-_]).{8,16}$/;
	var nameC=/^[가-힣A-Za-z0-9]{1,10}$/;
	var emailC=/^[0-9a-zA-Z]([-_.]?[0-9a-zA-Z])*@[0-9a-zA-Z]([-_.]?[0-9a-zA-Z])*.[a-zA-Z]{2,3}$/i;
	
	$("input[name='userpw']").on("keyup",function(){
		$("input[name='userpw']").attr("data-id","N");
		if($("input[name='userpw']").val()==""){
			$("#pwcheck").html("공백은 입력하실 수 없습니다.");
			$("input[name='userpw']").css({"border-color":"#ff0000","box-shadow":"inset 0 1px 1px rgb(0 0 0 / 8%), 0 0 5px rgb(255 0 0 / 60%)"});
		}else{
			if(pwC.test($("input[name='userpw']").val())){
				$("#pwcheck").html("사용가능한 비밀번호입니다.");
				$("input[name='userpw']").attr("data-id","Y");
				$("input[name='userpw']").css({"border-color":"#008000","box-shadow":"inset 0 1px 1px rgb(0 0 0 / 8%), 0 0 5px rgb(1 222 1 / 60%)"});
			}else{
				$("#pwcheck").html("8~16자 사이의 소문자와 숫자,특수문자를 모두 입력해주세요.");
				$("input[name='userpw']").css({"border-color":"#ff0000","box-shadow":"inset 0 1px 1px rgb(0 0 0 / 8%), 0 0 5px rgb(255 0 0 / 60%)"});
			}
		}
	});
	$("#pwcheckInput").on("keyup",function(){
		$("#pwcheckInput").attr("data-id","N");
		if($("input[name='userpw']").val()==$("#pwcheckInput").val()){
			$("#pwcheckcheck").html("비밀번호를 맞게 입력하셨습니다.");
			$("#pwcheckInput").attr("data-id","Y");
			$("#pwcheckInput").css({"border-color":"#008000","box-shadow":"inset 0 1px 1px rgb(0 0 0 / 8%), 0 0 5px rgb(1 222 1 / 60%)"});
		}else{
			$("#pwcheckcheck").html("비밀번호를 정확하게 입력해주세요.");
			$("#pwcheckInput").css({"border-color":"#ff0000","box-shadow":"inset 0 1px 1px rgb(0 0 0 / 8%), 0 0 5px rgb(255 0 0 / 60%)"});
		}
	});
	$("input[name='userEmail']").on("keyup",function(){
		$("input[name='userEmail']").attr("data-id","N");
		$("#emailDupliBtn").attr("value","N");
		$("#emailDupliBtn").html("중복확인");
		$("#emailDupliBtn").css({"background-color":"white","color":"black"});
		if($("input[name='userEmail']").val()==""){
			$("#emailcheck").html("공백은 입력하실 수 없습니다.");
			$("input[name='userEmail']").css({"border-color":"#ff0000","box-shadow":"inset 0 1px 1px rgb(0 0 0 / 8%), 0 0 5px rgb(255 0 0 / 60%)"});
		}else{
			if(emailC.test($("input[name='userEmail']").val())){
				$("#emailcheck").html("사용가능한 이메일입니다.");
				$("input[name='userEmail']").attr("data-id","Y");
				$("input[name='userEmail']").css({"border-color":"#008000","box-shadow":"inset 0 1px 1px rgb(0 0 0 / 8%), 0 0 5px rgb(1 222 1 / 60%)"});
			}else{
				$("#emailcheck").html("이메일 주소를 정확하게 입력해주세요.");
				$("input[name='userEmail']").css({"border-color":"#ff0000","box-shadow":"inset 0 1px 1px rgb(0 0 0 / 8%), 0 0 5px rgb(255 0 0 / 60%)"});
			}
		}
		if(originalUserEmail==$("input[name='userEmail']").val()){
			$("input[name='userEmail']").attr("data-id","Y");
			$("#emailDupliBtn").attr("value","Y");
		}
	});
	$("input[name='uname']").on("keyup",function(){
		$("input[name='uname']").attr("data-id","N");
		if($("input[name='uname']").val()==""){
			$("#namecheck").html("공백은 입력하실 수 없습니다.");
			$("input[name='uname']").css({"border-color":"#ff0000","box-shadow":"inset 0 1px 1px rgb(0 0 0 / 8%), 0 0 5px rgb(255 0 0 / 60%)"});
		}else{
			if(nameC.test($("input[name='uname']").val())){
				$("#namecheck").html("사용가능한 닉네임입니다.");
				$("input[name='uname']").attr("data-id","Y");
				$("input[name='uname']").css({"border-color":"#008000","box-shadow":"inset 0 1px 1px rgb(0 0 0 / 8%), 0 0 5px rgb(1 222 1 / 60%)"});
			}else{
				$("#namecheck").html("닉네임을 정확하게 입력해주세요.");
				$("input[name='uname']").css({"border-color":"#ff0000","box-shadow":"inset 0 1px 1px rgb(0 0 0 / 8%), 0 0 5px rgb(255 0 0 / 60%)"});
			}
		}
	});
	
	//이메일 중복체크
	$("#emailDupliBtn").on("click",function(e){
		e.preventDefault();
		if($("input[name='userEmail']").data("id")=="Y"){
			$.ajax({
				url:"/member/emailDupliChk",
				type:"post",
				dataType:"json",
				data:{"userEmail":$("input[name='userEmail']").val()},
				success:function(data){
					if(data==1){
						if($("input[name='userEmail']").val()==originalUserEmail){
							$("#emailDupliBtn").attr("value","Y");
							$("#emailDupliBtn").html("중복확인 완료");
							$("#emailDupliBtn").css({"background-color":"#c184ff","color":"white"});
						}else{
							alert("중복된 이메일 입니다.");
						}
					}else if(data==0){
						$("#emailDupliBtn").attr("value","Y");
						$("#emailDupliBtn").html("중복확인 완료");
						$("#emailDupliBtn").css({"background-color":"#c184ff","color":"white"});
					}
				}
			});
		}else{
			alert("이메일 양식에 맞게 입력해주세요.")
		}
		
	});
	
});
</script>
