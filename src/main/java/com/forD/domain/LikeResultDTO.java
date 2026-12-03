package com.forD.domain;

//공감을 누르거나 취소한 뒤의 상태
public record LikeResultDTO(boolean liked, int likeCount) {
}
