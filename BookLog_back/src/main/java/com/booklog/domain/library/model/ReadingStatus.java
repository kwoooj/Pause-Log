package com.booklog.domain.library.model;

/**
 * 독서 상태를 나타내는 Enum 세트
 * 기획 의도에 맞게 3가지 상태로 분류하며, DB의 ENUM 타입과 매핑됩니다.
 */
public enum ReadingStatus {
    WISH,       // 읽고 싶어요
    READING,    // 읽는 중
    COMPLETED   // 다 읽었어요
}
