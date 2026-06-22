/*
 * [오류 교정 6번 - 신규 이벤트 파일 자리표시자]
 *
 * 현재 파일은 향후 적용할 코드와 역할을 표시하는 주석만 포함한다.
 * 실행 가능한 타입을 선언하지 않으므로 현재 애플리케이션 동작에는 참여하지 않는다.
 *
 * 역할:
 * 인용구 또는 페이지처럼 매칭 결과에 영향을 주는 값이 실제로 변경됐을 때
 * 수정된 로그 ID를 커뮤니티 매칭 영역으로 전달한다.
 * 이벤트에는 수정 문자열을 복사하지 않고 logId만 전달하며,
 * 리스너가 DB에서 저장 완료된 최신 PauseLog를 다시 조회한다.
 */
package com.booklog.domain.pauselog.event;

public record PauseLogUpdatedEvent(Integer logId) {
}
