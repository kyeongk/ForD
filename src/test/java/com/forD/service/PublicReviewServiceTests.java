package com.forD.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.forD.domain.Criteria;
import com.forD.domain.LikeResultDTO;
import com.forD.mapper.PublicReviewMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PublicReviewServiceTests {

	private PublicReviewMapper mapper;
	private PublicReviewService service;

	@BeforeEach
	void setUp() {
		mapper = mock(PublicReviewMapper.class);
		service = new PublicReviewService(mapper);
	}

	@Test
	void sortIsLimitedToTheTwoKnownOrders() {
		service.getPage(1L, 1, "likes", null);
		verify(mapper).getList(any(), eq(1L), isNull(), eq(true));

		//그 밖의 값은 SQL 로 넘어가지 않고 최신순이 된다
		service.getPage(1L, 1, "likeCount desc; drop table member_tbl", "user1");
		verify(mapper).getList(any(), eq(1L), eq("user1"), eq(false));
	}

	@Test
	void pageBelowOneIsTreatedAsTheFirstPage() {
		service.getPage(1L, -5, "latest", null);

		ArgumentCaptor<Criteria> cri = ArgumentCaptor.forClass(Criteria.class);
		verify(mapper).getList(cri.capture(), anyLong(), any(), anyBoolean());
		assertEquals(0, cri.getValue().getSkipCount());
		assertEquals(PublicReviewService.PAGE_SIZE, cri.getValue().getAmount());
	}

	@Test
	void likingAReviewReturnsTheNewState() {
		when(mapper.countLikeable(7L, "user1")).thenReturn(1);
		when(mapper.isLiked(7L, "user1")).thenReturn(1);
		when(mapper.countLikes(7L)).thenReturn(3);

		LikeResultDTO result = service.setLike(7L, "user1", true);

		verify(mapper).like(7L, "user1");
		assertTrue(result.liked());
		assertEquals(3, result.likeCount());
	}

	@Test
	void privateMissingOrOwnReviewsCannotBeLiked() {
		when(mapper.countLikeable(7L, "user1")).thenReturn(0);

		assertNull(service.setLike(7L, "user1", true));
		verify(mapper, never()).like(anyLong(), anyString());
	}

	@Test
	void unlikingAlwaysWorksEvenAfterTheReviewWentPrivate() {
		//공개였을 때 누른 공감은 리뷰가 비공개로 바뀐 뒤에도 취소할 수 있어야 한다
		when(mapper.isLiked(7L, "user1")).thenReturn(0);
		when(mapper.countLikes(7L)).thenReturn(2);

		LikeResultDTO result = service.setLike(7L, "user1", false);

		verify(mapper).unlike(7L, "user1");
		verify(mapper, never()).countLikeable(anyLong(), anyString());
		assertFalse(result.liked());
		assertEquals(2, result.likeCount());
	}
}
