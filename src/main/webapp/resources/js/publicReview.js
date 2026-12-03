/**
 * 드라마 상세 화면의 "회차별 평균 평점" 그래프와 "모두의 리뷰"(공개 리뷰, 공감, 스포일러 가리기).
 *
 * 다른 회원이 쓴 글을 화면에 넣는 곳이므로, 글과 이름은 항상 text() 로 넣는다(html 로 넣지 않는다).
 * 줄바꿈(<br>)만 예외로 되살린다.
 */
var publicReviewUI=(function(){
	var SVG_NS="http://www.w3.org/2000/svg";
	//그래프 선과 점의 색. 흰 배경과의 대비(3:1 이상)를 확인한 값
	var SERIES_COLOR="#9b51e0";
	var GRID_COLOR="#e6e6e6";
	var TEXT_COLOR="#3c4043";
	var MUTED_COLOR="#777";
	var MAX_SCORE=5;

	var options={dramaId:null, loggedIn:false, totalEpisode:0};
	var sort="likes";
	var page=1;
	var scores=[];
	var selected=-1; //그래프에서 가리키고 있는 점의 순서

	function init(opt){
		options=$.extend(options, opt);
		$(".publicSort").on("click","button",function(){
			sort=$(this).data("sort");
			$(".publicSort button").removeClass("active").attr("aria-pressed","false");
			$(this).addClass("active").attr("aria-pressed","true");
			loadReviews(1);
		});
		$(".publicPaginationDiv").on("click","a",function(e){
			e.preventDefault();
			loadReviews(Number($(this).attr("href")));
		});
		$(".publicUl").on("click",".spoilerReveal",function(){
			$(this).siblings(".publicReviewText").removeClass("spoilerBlur");
			$(this).remove();
		});
		$(".publicUl").on("click",".likeBtn",toggleLike);
		var resizeTimer=null;
		$(window).on("resize",function(){
			clearTimeout(resizeTimer);
			resizeTimer=setTimeout(drawChart,150);
		});
		reload();
	}

	//내 리뷰를 쓰거나 고치거나 지운 뒤에도 부른다
	function reload(){
		loadReviews(page);
		loadScores();
	}

	/* ---------- 모두의 리뷰 ---------- */

	function loadReviews(targetPage){
		page=targetPage||1;
		$.getJSON("/epireview/public/"+options.dramaId+"/"+page,{sort:sort},function(data){
			//마지막 페이지의 리뷰가 모두 사라졌으면 앞 페이지를 다시 읽는다
			if(page>1&&data.list.length==0&&data.total>0){
				loadReviews(Math.ceil(data.total/10));
				return;
			}
			showReviews(data);
		});
	}

	function showReviews(data){
		var ul=$(".publicUl").empty();
		$(".publicCount").text(data.total>0?data.total:"");
		if(data.list.length==0){
			ul.append($("<p class='noneEpiReview'>").text("아직 공개된 리뷰가 없습니다."));
			$(".publicPaginationDiv").empty();
			return;
		}
		for(var i=0;i<data.list.length;i++){
			ul.append(reviewItem(data.list[i]));
		}
		showPagination(data.total);
	}

	function reviewItem(review){
		var li=$("<li class='publicReview'>").attr("data-id",review.id);
		var head=$("<div class='publicReviewHead'>");
		head.append($("<span class='publicEpi'>").text(review.epiNumber+"화"));
		head.append($("<span class='publicScore'>").text("★ "+review.score));
		head.append($("<span class='publicWriter'>").text(review.writer));
		head.append($("<span class='publicDate'>").text(epiReviewService.displayTime(review.regDate)));
		if(review.mine){
			head.append($("<span class='reviewBadge'>").text("내 리뷰"));
		}
		li.append(head);

		var body=$("<div class='publicReviewBody'>");
		var text=$("<div class='publicReviewText'>").html(epiReviewService.toSafeHtml(review.epiReview));
		body.append(text);
		if(review.spoiler){
			text.addClass("spoilerBlur");
			body.append($("<button type='button' class='spoilerReveal'>").text("스포일러가 포함된 리뷰입니다. 눌러서 보기"));
		}
		li.append(body);

		var like=$("<button type='button' class='likeBtn'>");
		like.append($("<i>").addClass(review.liked?"fas fa-thumbs-up":"far fa-thumbs-up"));
		like.append(document.createTextNode(" 공감 "));
		like.append($("<span class='likeCount'>").text(review.likeCount));
		like.attr("aria-pressed",review.liked?"true":"false");
		if(review.liked){
			like.addClass("liked");
		}
		if(review.mine){
			like.prop("disabled",true).attr("title","내 리뷰에는 공감할 수 없습니다");
		}
		li.append(like);
		return li;
	}

	function toggleLike(){
		var button=$(this);
		if(!options.loggedIn){
			alert("로그인하면 공감할 수 있습니다.");
			return;
		}
		var liked=button.hasClass("liked");
		button.prop("disabled",true);
		$.ajax({
			type:liked?"delete":"put",
			url:"/epireview/like/"+button.closest("li").data("id"),
			dataType:"json",
			success:function(result){
				button.toggleClass("liked",result.liked).attr("aria-pressed",result.liked?"true":"false");
				button.find("i").attr("class",result.liked?"fas fa-thumbs-up":"far fa-thumbs-up");
				button.find(".likeCount").text(result.likeCount);
			},
			error:function(){
				//그 사이에 리뷰가 지워졌거나 비공개로 바뀐 경우
				alert("공감할 수 없는 리뷰입니다.");
				loadReviews(page);
			},
			complete:function(){
				button.prop("disabled",false);
			}
		});
	}

	function showPagination(total){
		var last=Math.ceil(total/10);
		var box=$(".publicPaginationDiv").empty();
		if(last<=1){
			return;
		}
		var end=Math.min(Math.ceil(page/10)*10,last);
		var start=Math.ceil(page/10)*10-9;
		var ul=$("<ul class='pagination pull-right'>");
		if(start>1){
			ul.append(pageLink(start-1,"Previous",false));
		}
		for(var i=start;i<=end;i++){
			ul.append(pageLink(i,i,page==i));
		}
		if(end<last){
			ul.append(pageLink(end+1,"Next",false));
		}
		box.append(ul);
	}

	function pageLink(target,label,active){
		return $("<li class='page-item'>").toggleClass("active",active)
			.append($("<a class='page-link'>").attr("href",target).text(label));
	}

	/* ---------- 회차별 평균 평점 그래프 ---------- */

	function loadScores(){
		$.getJSON("/epireview/public/"+options.dramaId+"/scores",function(data){
			scores=data;
			selected=-1;
			drawChart();
			drawTable();
		});
	}

	function svg(name,attrs){
		var el=document.createElementNS(SVG_NS,name);
		for(var key in attrs){
			el.setAttribute(key,attrs[key]);
		}
		return el;
	}

	function label(x,y,text,attrs){
		var el=svg("text",$.extend({x:x,y:y,"font-size":11,fill:MUTED_COLOR},attrs));
		el.textContent=text;
		return el;
	}

	function drawChart(){
		var box=$("#scoreChart");
		if(box.length==0){
			return;
		}
		box.empty();
		if(scores.length==0){
			box.append($("<p class='chartEmpty'>").text("아직 회차별 평점이 없습니다."));
			$(".scoreTableDetails").hide();
			return;
		}
		$(".scoreTableDetails").show();

		var width=Math.max(box.width(),280);
		var height=220;
		var margin={top:24,right:16,bottom:36,left:30};
		var innerW=width-margin.left-margin.right;
		var innerH=height-margin.top-margin.bottom;
		//가로축은 1화부터 마지막 회차까지. 리뷰가 없는 회차는 비워 둔다
		var lastEpisode=Math.max(Number(options.totalEpisode)||0,scores[scores.length-1].epiNumber,2);
		function xOf(epiNumber){ return margin.left+(epiNumber-1)/(lastEpisode-1)*innerW; }
		function yOf(score){ return margin.top+(MAX_SCORE-score)/MAX_SCORE*innerH; }

		var root=svg("svg",{width:width,height:height,viewBox:"0 0 "+width+" "+height,role:"img",tabindex:0,
			"aria-label":"회차별 평균 평점 그래프. 좌우 화살표 키로 회차를 옮길 수 있습니다."});

		//가로 눈금선과 세로축 숫자(0~5점)
		for(var score=0;score<=MAX_SCORE;score++){
			root.appendChild(svg("line",{x1:margin.left,x2:width-margin.right,y1:yOf(score),y2:yOf(score),stroke:GRID_COLOR,"stroke-width":1}));
			root.appendChild(label(margin.left-8,yOf(score)+4,score,{"text-anchor":"end"}));
		}
		//가로축 숫자(회차). 좁으면 건너뛰며 적는다
		var step=Math.max(1,Math.ceil(lastEpisode/Math.max(1,Math.floor(innerW/34))));
		for(var episode=1;episode<=lastEpisode;episode+=step){
			root.appendChild(label(xOf(episode),height-margin.bottom+16,episode,{"text-anchor":"middle"}));
		}
		root.appendChild(label(width-margin.right,height-4,"회차",{"text-anchor":"end"}));

		//마우스가 가리키는 회차를 보여주는 세로선 (점 아래에 깔리도록 먼저 그린다)
		var crosshair=svg("line",{y1:margin.top,y2:margin.top+innerH,stroke:MUTED_COLOR,"stroke-width":1,visibility:"hidden"});
		root.appendChild(crosshair);

		//선. 리뷰가 없는 회차를 건너뛸 때는 잇지 않는다
		var path="";
		for(var i=0;i<scores.length;i++){
			var connected=i>0&&scores[i].epiNumber==scores[i-1].epiNumber+1;
			path+=(connected?"L":"M")+xOf(scores[i].epiNumber)+" "+yOf(scores[i].avgScore)+" ";
		}
		root.appendChild(svg("path",{d:path,fill:"none",stroke:SERIES_COLOR,"stroke-width":2,"stroke-linejoin":"round","stroke-linecap":"round"}));

		var dots=[];
		for(var j=0;j<scores.length;j++){
			var dot=svg("circle",{cx:xOf(scores[j].epiNumber),cy:yOf(scores[j].avgScore),r:4,fill:SERIES_COLOR,stroke:"#fff","stroke-width":2});
			root.appendChild(dot);
			dots.push(dot);
		}

		//숫자는 가장 높은 회차와 가장 낮은 회차에만 적는다. 나머지는 가리키면 나오고, 표에도 있다
		var highest=0, lowest=0;
		for(var k=1;k<scores.length;k++){
			if(scores[k].avgScore>scores[highest].avgScore){ highest=k; }
			if(scores[k].avgScore<scores[lowest].avgScore){ lowest=k; }
		}
		function valueLabel(index){
			root.appendChild(label(xOf(scores[index].epiNumber),yOf(scores[index].avgScore)-9,scores[index].avgScore,
				{"text-anchor":"middle",fill:TEXT_COLOR,"font-weight":600}));
		}
		valueLabel(highest);
		if(scores[lowest].avgScore<scores[highest].avgScore
				&&Math.abs(xOf(scores[lowest].epiNumber)-xOf(scores[highest].epiNumber))>=34){
			valueLabel(lowest);
		}

		var tooltip=$("<div class='chartTooltip'>").hide();
		box.append(root).append(tooltip);

		function select(index){
			if(selected>=0&&dots[selected]){
				dots[selected].setAttribute("r",4);
			}
			selected=index;
			if(index<0){
				crosshair.setAttribute("visibility","hidden");
				tooltip.hide();
				return;
			}
			var point=scores[index];
			var x=xOf(point.epiNumber);
			dots[index].setAttribute("r",6);
			crosshair.setAttribute("x1",x);
			crosshair.setAttribute("x2",x);
			crosshair.setAttribute("visibility","visible");
			tooltip.empty()
				.append($("<strong>").text("★ "+point.avgScore))
				.append($("<span>").text(point.epiNumber+"화 · 리뷰 "+point.reviewCount+"개"))
				.show();
			//그래프 밖으로 나가지 않게 좌우를 맞춘다
			var left=Math.min(Math.max(x-tooltip.outerWidth()/2,0),width-tooltip.outerWidth());
			var top=yOf(point.avgScore)-tooltip.outerHeight()-12;
			tooltip.css({left:left,top:top<0?yOf(point.avgScore)+12:top});
		}

		function nearest(clientX){
			var x=clientX-root.getBoundingClientRect().left;
			var best=0;
			for(var n=1;n<scores.length;n++){
				if(Math.abs(xOf(scores[n].epiNumber)-x)<Math.abs(xOf(scores[best].epiNumber)-x)){
					best=n;
				}
			}
			return best;
		}

		$(root).on("pointermove pointerdown",function(e){
			select(nearest(e.clientX));
		}).on("pointerleave blur",function(){
			select(-1);
		}).on("focus",function(){
			if(selected<0){ select(0); }
		}).on("keydown",function(e){
			if(e.key=="ArrowRight"||e.key=="ArrowLeft"){
				e.preventDefault();
				var next=selected+(e.key=="ArrowRight"?1:-1);
				select(Math.min(Math.max(next,0),scores.length-1));
			}
		});
	}

	//그래프와 같은 내용을 표로도 볼 수 있게 한다
	function drawTable(){
		var body=$(".scoreTable tbody").empty();
		for(var i=0;i<scores.length;i++){
			body.append($("<tr>")
				.append($("<td>").text(scores[i].epiNumber+"화"))
				.append($("<td>").text(scores[i].avgScore))
				.append($("<td>").text(scores[i].reviewCount)));
		}
	}

	return {init:init, reload:reload};
})();
