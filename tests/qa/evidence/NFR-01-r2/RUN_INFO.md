# NFR-01 2차 평가 실행 정보 (QA-017, FIX-005 PR #48)

| 항목 | 값 |
|---|---|
| 일시 | 2026-12-05 13:12:48 ~ 13:22:11 (KST) |
| 서버 | develop `ced5148` + PR #48 `8d8d92b`의 병합 트리(`git merge-tree`, 충돌 없음, tree 11d9afd) bootJar, 포트 8080 |
| 빌드 | #48 단독 `./gradlew build` 154/154, 병합 트리 158/158 |
| AI | 실제 Ollama `exaone3.5:2.4b` (1차와 같음. temperature 0, format json, timeout 60s) |
| DB | `documind_eval` (D-95). 문서 4개(DOC-A=1 ~ DOC-D=4)는 1차와 같고 Chunk도 같다. 질문 테이블에는 1차 87건이 남아 있지만 검색에는 쓰이지 않는다. 2차 질문 id는 88~174 |
| 범위·반복·채점 | 1차와 같다: 전체 문서 범위, 29문항 × 3회, SCORING d6671d4, 문항별 가장 나쁜 회차 |
| 실행기·채점기 | `tests/qa/eval/run/run_eval.py`, `grade_eval.py` (1차와 같은 파일) + `human_review.json` |

## 파일

- `raw_eval.json`, `run_console.txt`: 원자료
- `auto_grade.md` / `auto_grade_detail.json`: 지표와 문항별 판정
- `human_review.json`: 사람 검토. Q24 HALL=있음으로 바꿈(숫자 검사로는 못 잡는 지어낸 규정)
- `invalid_reasons.json`: 서버 로그의 거부 사유 33건(FIX-005로 인용문 앞 100자가 남음)과 원인 분류
- `invalid_hidden_answers.json`: INVALID 응답의 숨은 답변 본문(DB SELECT). 공식 지표에는 쓰지 않음
- `RESULT.md`: 1차/2차 비교와 해석
