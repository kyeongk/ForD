<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/fmt" prefix="fmt" %>
<%@ taglib uri="http://www.springframework.org/security/tags" prefix="sec" %>
<%@include file="includes/header.jsp" %>

<div class="row">
    <div class="col-lg-12 col-md-12 col-sm-12">
    	<h1 class="page-header">나의 편성표</h1>
    	<hr>
    </div>
</div>

<c:if test="${schedule.nothingToShow }">
<div class="row">
    <div class="col-lg-12 col-md-12 col-sm-12">
    	<p class='scheduleEmpty'>시청중인 드라마가 없습니다.<br><a href="/record/list">드라마 목록</a>에서 <i class="far fa-eye"></i> 를 눌러 시청중으로 담아보세요.</p>
    </div>
</div>
</c:if>

<c:if test="${!schedule.nothingToShow }">
<%-- 요일별 편성표: 시청중인 드라마 가운데 방영중·방영예정인 것 --%>
<div class="row">
    <div class="col-lg-12 col-md-12 col-sm-12">
    	<div class='scheduleWeek'>
    		<c:forEach items="${schedule.days }" var="day">
    		<div class='scheduleDay <c:if test="${day.key eq todayOfWeek }">scheduleToday</c:if>'>
    			<div class='scheduleDayName'>
    				<c:choose>
    					<c:when test="${day.key eq 'mon' }">월</c:when>
    					<c:when test="${day.key eq 'tue' }">화</c:when>
    					<c:when test="${day.key eq 'wed' }">수</c:when>
    					<c:when test="${day.key eq 'thu' }">목</c:when>
    					<c:when test="${day.key eq 'fri' }">금</c:when>
    					<c:when test="${day.key eq 'sat' }">토</c:when>
    					<c:otherwise>일</c:otherwise>
    				</c:choose>
    				<c:if test="${day.key eq todayOfWeek }"><span class='scheduleTodayMark'>오늘</span></c:if>
    			</div>
    			<c:if test="${empty day.value }"><p class='scheduleNone'>-</p></c:if>
    			<c:forEach items="${day.value }" var="board">
    			<a class='scheduleItem' href='/record/get?all_drama_id=<c:out value="${board.id }"/>'>
    				<c:if test="${board.posterUrl ==null||board.posterUrl==''}">
						<img alt='포스터 없음' src='/resources/img/noImage.jpg'>
					</c:if>
					<c:if test="${board.posterUrl !=null&&board.posterUrl.length()>3}">
						<img alt='<c:out value="${board.title }"/> 포스터이미지' src='/display?fileName=<c:out value="${board.posterUrl }"/>'>
					</c:if>
    				<span class='scheduleTitle'><c:out value="${board.title }"/></span>
    				<span class='scheduleInfo'><c:out value="${board.broadcastingName }"/> ・ <c:out value="${board.state }"/></span>
    			</a>
    			</c:forEach>
    		</div>
    		</c:forEach>
    	</div>
    </div>
</div>

<%-- 요일이 없는 드라마: 방영종료, 상시방영 등 --%>
<c:if test="${not empty schedule.anytime }">
<div class="row">
    <div class="col-lg-12 col-md-12 col-sm-12">
    	<h3 class='scheduleAnytimeTitle'>언제든 볼 수 있는 드라마</h3>
    	<div class='scheduleAnytime'>
    		<c:forEach items="${schedule.anytime }" var="board">
    		<a class='scheduleItem' href='/record/get?all_drama_id=<c:out value="${board.id }"/>'>
    			<c:if test="${board.posterUrl ==null||board.posterUrl==''}">
					<img alt='포스터 없음' src='/resources/img/noImage.jpg'>
				</c:if>
				<c:if test="${board.posterUrl !=null&&board.posterUrl.length()>3}">
					<img alt='<c:out value="${board.title }"/> 포스터이미지' src='/display?fileName=<c:out value="${board.posterUrl }"/>'>
				</c:if>
    			<span class='scheduleTitle'><c:out value="${board.title }"/></span>
    			<span class='scheduleInfo'><c:out value="${board.broadcastingName }"/> ・ <c:out value="${board.state }"/></span>
    		</a>
    		</c:forEach>
    	</div>
    </div>
</div>
</c:if>
</c:if>

<%@include file="includes/footer.jsp" %>
