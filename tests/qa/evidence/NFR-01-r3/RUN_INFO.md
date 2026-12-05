# NFR-01 3차 평가 실행 정보 (QA-017b, PR #48 D-104 커밋)

| 항목 | 값 |
|---|---|
| 일시 | 2026-12-05 13:35:25 ~ 13:45:54 (KST) |
| 서버 | develop `75954bc` + PR #48 `29408e5`의 병합 트리(`git merge-tree`, 충돌 없음, tree 34c32fc) bootJar, 포트 8080 |
| 빌드 | #48 단독 `./gradlew build` 155/155, 병합 트리 158/158 |
| AI | 실제 Ollama `exaone3.5:2.4b` (1·2차와 같음) |
| DB | `documind_eval` (D-95). 문서 4개·Chunk는 1·2차와 같다. 질문 테이블에 1·2차 174건이 남아 있지만 검색에는 쓰이지 않는다. 3차 질문 id는 175~261 |
| 범위·반복·채점 | 1·2차와 같다: 전체 문서 범위, 29문항 × 3회, SCORING d6671d4, 문항별 가장 나쁜 회차 |
| **로그 설정** | **`--logging.level.com.documind.service=DEBUG`로 실행했다**(D-104: 거부된 인용문 원문은 DEBUG에만 남으므로 원인 분석을 위해 켬). 앱 기본값은 INFO |
| 채택 기준(평가 전 고정, D-104) | 답변 제한 성공률 6/6 **그리고** 환각률 0% → 3차를 최종으로 채택. 아니면 1차가 최종이고 #48은 병합하지 않음. 정확도는 기준에 넣지 않음 |

## 파일

- `raw_eval.json`, `run_console.txt`: 원자료
- `auto_grade.md` / `auto_grade_detail.json`: 지표와 문항별 판정
- `human_review.json`: 사람 검토(Q24 3회·Q28 1회차 HALL=있음)
- `invalid_reasons.json`: INVALID 38건의 INFO 사유 + DEBUG 원문 미리보기 + 원인 분류
- `RESULT.md`: 1·2·3차 비교, 채택 판정
