package com.booklog.external.springai.util;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 한국어 텍스트에서 의미 있는 단어 빈도를 계산하는 유틸리티.
 *
 * - 공백 기준 토크나이징 후 조사 suffix 제거로 명사형 정규화
 * - 불용어(조사·접속사·대명사·동사·형용사 기본형) 제거
 * - 페이지 정보 병행 추적 (최대 3개)
 */
public class WordFrequencyUtil {

    private WordFrequencyUtil() {}

    /** 분석 단위: 텍스트 + 출처 페이지 번호 */
    public record TextEntry(String text, Integer pageNum) {}

    /** 분석 결과: 정규화 단어 + 출현 횟수 + 출처 페이지 목록 */
    public record WordEntry(String word, int count, List<Integer> pages) {}

    // ── 불용어 집합 ──────────────────────────────────────────────────────────
    private static final Set<String> STOP_WORDS = Set.of(
        // 단음절 조사
        "이", "가", "을", "를", "은", "는", "에", "의", "와", "과", "도", "만", "로", "나",
        // 이음절 이상 조사·어미
        "에서", "에게", "한테", "부터", "까지", "보다", "처럼", "로서", "로써",
        "에게서", "한테서", "에서는", "에게는", "에서도", "에게도", "에서만", "에만",
        "로는", "로도", "로만", "이고", "이며", "이나", "이랑",
        // 대명사·지시사
        "이것", "저것", "그것", "이게", "저게", "그게", "이걸", "저걸", "그걸",
        "여기", "저기", "거기", "어디", "이곳", "그곳", "저곳",
        "나는", "나를", "내가", "나도", "나만", "저는", "저를", "제가", "저도",
        "그는", "그가", "그를", "그녀", "그녀는", "그녀가", "그녀를",
        "우리", "우리가", "우리를", "우리는", "우리도",
        "그들", "그들이", "그들을", "그들은",
        "당신", "당신이", "당신을", "당신은",
        "자신", "자기", "스스로",
        // 접속사
        "그리고", "하지만", "그러나", "그래서", "그런데", "그래도", "또한", "또는",
        "따라서", "왜냐하면", "즉", "다만", "단지", "오히려", "게다가", "더구나",
        "이렇게", "저렇게", "그렇게", "어떻게",
        // 부사
        "다시", "이미", "바로", "그냥", "정말", "진짜", "아주", "매우", "너무",
        "가장", "더", "덜", "함께", "같이", "혼자", "모두", "모든", "각각", "서로",
        "조금", "약간", "많이", "적게", "크게", "작게", "항상", "언제나", "늘",
        "아직", "벌써", "드디어", "마침내", "비로소", "역시", "물론", "특히",
        "조금도", "전혀", "결코", "반드시", "꼭",
        // 동사·형용사 활용형
        "있다", "없다", "하다", "되다", "같다", "이다", "않다", "못하다",
        "있는", "없는", "하는", "되는", "같은", "있고", "없고", "하고",
        "있어", "없어", "해서", "돼서", "같아",
        "한다", "됩니다", "해요", "했다", "됐다", "있어요", "없어요", "같아요",
        "하게", "하며", "하면", "했고", "됐고", "하겠다", "있었다", "없었다",
        "한다고", "했다고", "된다고", "된다",
        // 것·수 구문
        "것이", "것을", "것은", "것도", "것만", "것에", "것으로", "것들",
        "것이다", "것입니다", "것이에요",
        "수가", "수를", "수는", "수도", "수만",
        // 이유·목적
        "때문", "때문에", "때문이다",
        "위해", "위한", "위하여",
        "대해", "대한", "대하여",
        "통해", "통한", "통하여",
        "따라", "따른",
        // 지시 관형사
        "이런", "저런", "그런", "어떤", "무슨", "어떠한", "이러한", "그러한",
        "이때", "그때", "저때"
    );

    /**
     * 조사 suffix 순서 목록 (긴 것 먼저 — 최장 일치 우선).
     * 제거 후 남은 어근이 2자 이상인 경우에만 적용.
     */
    private static final List<String> PARTICLE_SUFFIXES = List.of(
        "에게서", "한테서", "에서는", "에게는", "에서도", "에게도", "에서만",
        "에서", "에게", "한테", "부터", "까지", "으로", "로서", "로써",
        "이다", "이고", "이며", "이나", "이랑", "에는", "에도", "에만",
        "로는", "로도", "로만",
        "이", "가", "을", "를", "은", "는", "에", "의", "와", "과", "도", "만", "로",
        "서", "고", "며", "면", "야", "아"
    );

    /** 조사 제거 후 정규화된 어근 반환 (2자 미만이면 빈 문자열) */
    private static String normalize(String token) {
        // 앞뒤 특수문자 제거
        String w = token.replaceAll("^[^가-힣a-zA-Z0-9]+|[^가-힣a-zA-Z0-9]+$", "");
        if (w.length() < 2) return "";

        for (String suffix : PARTICLE_SUFFIXES) {
            if (w.endsWith(suffix)) {
                String root = w.substring(0, w.length() - suffix.length());
                if (root.length() >= 2) return root;
            }
        }
        return w;
    }

    /**
     * TextEntry 목록에서 의미 단어 빈도 Top N을 추출합니다.
     *
     * @param entries 텍스트 + 페이지 번호 쌍 목록
     * @param topN    반환할 상위 단어 수
     */
    public static List<WordEntry> topWords(List<TextEntry> entries, int topN) {
        if (entries == null || entries.isEmpty()) return Collections.emptyList();

        // 정규화 단어 → 출현 횟수
        Map<String, Integer> countMap = new LinkedHashMap<>();
        // 정규화 단어 → 페이지 번호 집합 (정렬)
        Map<String, TreeSet<Integer>> pagesMap = new LinkedHashMap<>();

        for (TextEntry entry : entries) {
            if (entry.text() == null || entry.text().isBlank()) continue;

            String[] tokens = entry.text()
                    .replaceAll("[^가-힣a-zA-Z0-9\\s]", " ")
                    .split("\\s+");

            for (String raw : tokens) {
                String normalized = normalize(raw.trim());
                if (normalized.length() < 2)           continue;
                if (normalized.matches("\\d+"))         continue;  // 순수 숫자
                if (STOP_WORDS.contains(normalized))    continue;
                if (STOP_WORDS.contains(raw.trim()))    continue;  // 원형도 불용어 체크

                countMap.merge(normalized, 1, Integer::sum);
                if (entry.pageNum() != null) {
                    pagesMap.computeIfAbsent(normalized, k -> new TreeSet<>())
                            .add(entry.pageNum());
                }
            }
        }

        return countMap.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(topN)
                .map(e -> {
                    List<Integer> pages = new ArrayList<>(
                            pagesMap.getOrDefault(e.getKey(), new TreeSet<>())
                    );
                    if (pages.size() > 3) pages = pages.subList(0, 3);
                    return new WordEntry(e.getKey(), e.getValue(), pages);
                })
                .collect(Collectors.toList());
    }
}
