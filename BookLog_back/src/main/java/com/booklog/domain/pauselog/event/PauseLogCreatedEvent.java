package com.booklog.domain.pauselog.event;

/**
 * 퍼즈 로그 저장 완료 후 유사 구절 매칭을 시작하는 이벤트.
 * 기준 로그의 최신 정보는 트랜잭션 커밋 후 리스너가 DB에서 다시 조회한다.
 * [검증 결과] logId 단일 값으로 발행부와 리스너의 타입 연결 및 JDK 21 컴파일을 통과했다.
 */
public record PauseLogCreatedEvent(Integer logId) {
}
