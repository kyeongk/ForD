package com.forD;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.forD.domain.EpiReviewVO;
import com.forD.domain.EpisodeScoreDTO;
import com.forD.domain.MyStatsDTO;
import com.forD.domain.PublicReviewDTO;
import com.forD.domain.PublicReviewPageDTO;
import com.forD.mapper.EpiReviewMapper;
import com.forD.service.MyStatsService;
import com.forD.service.PublicReviewService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

//실제 MySQL 에 대고 리뷰 공개/공감/스포일러, 회차별 평균 평점, 나의 시청 기록 SQL 을 확인하는 테스트.
//DB 가 있어야 해서 평소 빌드에서는 건너뛰고, 환경변수 FORD_DB_IT=true 를 줬을 때만 돈다.
//(테스트가 넣은 데이터는 끝나면 되돌린다)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named = "FORD_DB_IT", matches = "true")
class ReviewFeaturesDbTests {

	@Autowired
	private MockMvc mvc;
	@Autowired
	private JdbcTemplate jdbc;
	@Autowired
	private EpiReviewMapper epiReviewMapper;
	@Autowired
	private PublicReviewService publicReviews;
	@Autowired
	private MyStatsService myStats;

	private long dramaId;

	@BeforeEach
	void setUp() {
		for (String[] member : new String[][] { { "rv_writer", "김작가" }, { "rv_reader", "이독자" }, { "rv_other", "박다른" } }) {
			jdbc.update("insert into member_tbl (userid, userpw, uname, useremail) values (?, 'x', ?, ?)",
					member[0], member[1], member[0] + "@example.com");
		}
		jdbc.update("insert into all_drama_tbl (title, broadcastingName, state, totalEpisode) values ('테스트드라마', 'tvN', '방영종료', 16)");
		dramaId = jdbc.queryForObject("select last_insert_id()", Long.class);
	}

	private long review(String userid, int epiNumber, double score, String text, boolean shared, boolean spoiler) {
		EpiReviewVO review = new EpiReviewVO();
		review.setAll_drama_id(dramaId);
		review.setUserid(userid);
		review.setEpiNumber(epiNumber);
		review.setScore((float) score);
		review.setEpiReview(text);
		review.setShared(shared);
		review.setSpoiler(spoiler);
		assertEquals(1, epiReviewMapper.insert(review));
		return jdbc.queryForObject("select last_insert_id()", Long.class);
	}

	private List<PublicReviewDTO> list(String sort, String viewer) {
		return publicReviews.getPage(dramaId, 1, sort, viewer).getList();
	}

	@Test
	void onlyReviewsTheWriterSharedAreListed() {
		review("rv_writer", 1, 4.5, "공개한 리뷰", true, false);
		review("rv_writer", 2, 3, "나만 보는 리뷰", false, false);
		review("rv_other", 1, 5, "다른 사람의 비공개 리뷰", false, true);
		review("rv_other", 2, 5, "   ", true, false); //평점만 있고 글이 없는 리뷰

		PublicReviewPageDTO page = publicReviews.getPage(dramaId, 1, "latest", null);

		assertEquals(1, page.getTotal());
		assertEquals("공개한 리뷰", page.getList().get(0).getEpiReview());
	}

	@Test
	void sharedAndSpoilerFlagsAreSavedAndCanBeChangedBack() {
		long id = review("rv_writer", 1, 4, "처음에는 공개", true, true);
		EpiReviewVO saved = epiReviewMapper.detail(id, "rv_writer");
		assertTrue(saved.isShared());
		assertTrue(saved.isSpoiler());

		saved.setShared(false);
		saved.setSpoiler(false);
		assertEquals(1, epiReviewMapper.modify(saved));

		assertFalse(epiReviewMapper.detail(id, "rv_writer").isShared());
		assertEquals(0, publicReviews.getPage(dramaId, 1, "latest", null).getTotal());
	}

	@Test
	void writerIsShownOnlyAsAMaskedName() throws Exception {
		review("rv_writer", 1, 4.5, "스포일러 있음", true, true);

		PublicReviewDTO shown = list("latest", null).get(0);
		assertEquals("김**", shown.getWriter());
		assertTrue(shown.isSpoiler());

		//로그인하지 않아도 볼 수 있고, 응답 어디에도 작성자의 아이디나 전체 이름이 없다
		String body = mvc.perform(get("/epireview/public/" + dramaId + "/1").param("sort", "latest"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.total").value(1))
				.andExpect(jsonPath("$.list[0].writer").value("김**"))
				.andReturn().getResponse().getContentAsString();
		assertFalse(body.contains("rv_writer"), body);
		assertFalse(body.contains("김작가"), body);
	}

	@Test
	void likesAreCountedOncePerMemberAndOrderTheList() {
		long first = review("rv_writer", 1, 4, "먼저 쓴 리뷰", true, false);
		long second = review("rv_other", 2, 3, "나중에 쓴 리뷰", true, false);
		jdbc.update("update epi_review_tbl set regDate=date_sub(now(), interval 1 day) where id=?", first);

		assertTrue(publicReviews.setLike(first, "rv_reader", true).liked());
		assertEquals(1, publicReviews.setLike(first, "rv_reader", true).likeCount()); //두 번 눌러도 한 번
		assertEquals(2, publicReviews.setLike(first, "rv_other", true).likeCount());

		assertEquals(List.of(first, second), list("likes", "rv_reader").stream().map(PublicReviewDTO::getId).toList());
		assertEquals(List.of(second, first), list("latest", "rv_reader").stream().map(PublicReviewDTO::getId).toList());

		PublicReviewDTO seenByReader = list("likes", "rv_reader").get(0);
		assertTrue(seenByReader.isLiked());
		assertFalse(seenByReader.isMine());
		PublicReviewDTO seenByWriter = list("likes", "rv_writer").get(0);
		assertFalse(seenByWriter.isLiked());
		assertTrue(seenByWriter.isMine());
		assertFalse(list("likes", null).get(0).isLiked());

		assertEquals(1, publicReviews.setLike(first, "rv_reader", false).likeCount());
	}

	@Test
	void ownPrivateOrMissingReviewsCannotBeLiked() {
		long own = review("rv_writer", 1, 4, "내 리뷰", true, false);
		long hidden = review("rv_other", 1, 4, "비공개", false, false);

		assertNull(publicReviews.setLike(own, "rv_writer", true));
		assertNull(publicReviews.setLike(hidden, "rv_reader", true));
		assertNull(publicReviews.setLike(-1L, "rv_reader", true));
		assertEquals(0, jdbc.queryForObject("select count(*) from epi_review_like_tbl where reviewId in (?, ?)", Integer.class, own, hidden));
	}

	@Test
	void likeEndpointsUseTheLoggedInMember() throws Exception {
		long id = review("rv_writer", 1, 4, "공개 리뷰", true, false);

		mvc.perform(put("/epireview/like/" + id).with(csrf())).andExpect(status().is3xxRedirection());
		mvc.perform(put("/epireview/like/" + id).with(user("rv_reader").roles("USER")).with(csrf()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.liked").value(true))
				.andExpect(jsonPath("$.likeCount").value(1));
		mvc.perform(put("/epireview/like/" + id).with(user("rv_writer").roles("USER")).with(csrf()))
				.andExpect(status().isNotFound());
		mvc.perform(delete("/epireview/like/" + id).with(user("rv_reader").roles("USER")).with(csrf()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.liked").value(false))
				.andExpect(jsonPath("$.likeCount").value(0));
	}

	@Test
	void likesDisappearWithTheReview() {
		long id = review("rv_writer", 1, 4, "지워질 리뷰", true, false);
		publicReviews.setLike(id, "rv_reader", true);

		assertEquals(1, epiReviewMapper.remove(id, "rv_writer"));

		assertEquals(0, jdbc.queryForObject("select count(*) from epi_review_like_tbl where reviewId=?", Integer.class, id));
	}

	@Test
	void episodeScoresAverageEveryMembersReviews() throws Exception {
		review("rv_writer", 1, 4, "a", true, false);
		review("rv_other", 1, 5, "b", false, false); //비공개 리뷰의 평점도 평균에는 들어간다
		review("rv_writer", 3, 2.5, null, false, false);

		List<EpisodeScoreDTO> scores = publicReviews.getEpisodeScores(dramaId);

		assertEquals(2, scores.size());
		assertEquals(1, scores.get(0).getEpiNumber());
		assertEquals(4.5, scores.get(0).getAvgScore());
		assertEquals(2, scores.get(0).getReviewCount());
		assertEquals(3, scores.get(1).getEpiNumber());

		mvc.perform(get("/epireview/public/" + dramaId + "/scores"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].avgScore").value(4.5))
				.andExpect(jsonPath("$[1].reviewCount").value(1));
	}

	@Test
	void myStatsSummariseOnlyMyOwnRecords() {
		jdbc.update("insert into watched_drama_tbl (all_drama_id, avgScore, userid) values (?, 5, 'rv_writer')", dramaId);
		jdbc.update("insert into watching_drama_tbl (all_drama_id, userid) values (?, 'rv_writer')", dramaId);
		jdbc.update("insert into wishes_drama_tbl (all_drama_id, userid) values (?, 'rv_other')", dramaId);
		long shared = review("rv_writer", 1, 4.5, "공개", true, false);
		review("rv_writer", 2, 4.5, "비공개", false, false);
		review("rv_writer", 3, 3, null, false, false);
		review("rv_other", 1, 1, "남의 리뷰", true, false);
		publicReviews.setLike(shared, "rv_reader", true);
		publicReviews.setLike(shared, "rv_other", true);

		MyStatsDTO stats = myStats.get("rv_writer");

		assertEquals(1, stats.getWatchedCount());
		assertEquals(1, stats.getWatchingCount());
		assertEquals(0, stats.getWishesCount());
		assertEquals(3, stats.getReviewCount());
		assertEquals(4.0, stats.getAvgScore());
		assertEquals(2, stats.getReceivedLikes());
		assertEquals(2, stats.getScoreBars().get(8).count()); //4.5점 두 개
		assertTrue(stats.getScoreBars().get(8).top());
		assertEquals(1, stats.getScoreBars().get(5).count()); //3점 한 개
		//시청완료와 시청중에 같이 들어 있는 드라마는 한 번만 센다
		assertEquals(1, stats.getTopBroadcasters().size());
		assertEquals("tvN", stats.getTopBroadcasters().get(0).getName());
		assertEquals(1, stats.getTopBroadcasters().get(0).getCount());
	}

	@Test
	void memberWithoutRecordsGetsAnEmptySummary() {
		MyStatsDTO stats = myStats.get("rv_reader");

		assertTrue(stats.isNothingToShow());
		assertNull(stats.getAvgScore());
		assertEquals(10, stats.getScoreBars().size());
		assertTrue(stats.getTopBroadcasters().isEmpty());
	}
}
