# NFR-01 정확도 평가 실행 정보

| 항목 | 값 |
|---|---|
| 일시 | 2026-12-05 12:47:03 ~ 12:56:22 (KST) |
| 서버 | develop `6cc8b54` bootJar (`git archive` 사본 빌드, 빌드 통과), 포트 8080 (QA) |
| AI | 실제 Ollama, `DOCUMIND_AI_PROVIDER=ollama`, `DOCUMIND_AI_MODEL=exaone3.5:2.4b` (temperature 0, format json, timeout 60s, 앱 기본값) |
| DB | `documind_eval` (D-95 평가 전용). 실행 전 API 확인: 문서 4개(DOC-A=1, DOC-B=2, DOC-C=3, DOC-D=4), 질문 0개 |
| 범위 | 전체 문서 범위(질문에 documentId 없음) |
| 평가셋 | `tests/qa/eval/questions.csv` 29문항. 기대 답변·채점 기준은 실행 전에 사용자 검토를 마침(`SCORING.md`, d6671d4) |
| 반복 | 3회. 문항마다 가장 나쁜 회차로 채점(SCORING 2절) |
| 실행기 | `tests/qa/eval/run/run_eval.py` (클라이언트에서 왕복 시간 측정, 요청 timeout 300s) |
| 채점기 | `tests/qa/eval/run/grade_eval.py` (자동 1차 채점) + `human_review.json` (QA가 답변 원문을 읽고 확인한 메모. 자동 판정을 바꾼 문항은 없음) |
| Mock 여부 | Mock 아님. 이 결과만 실제 AI 정확도로 집계함 |

## 파일

- `raw_eval.json`: 원자료(문서 목록, Chunk 원문 맵, 응답 87건 원문)
- `run_console.txt`: 실행 중 콘솔 출력(회차, 문항, HTTP 코드, 상태, 초)
- `auto_grade.md` / `auto_grade_detail.json`: 지표와 문항별 판정
- `human_review.json`: 사람 검토 메모
- `invalid_hidden_answers.json`: INVALID_EVIDENCE 응답에서 화면에 보이지 않은 답변 본문(DB `answer.text`를 SELECT로 읽음)과 필수 요소 포함 여부. 공식 지표에는 쓰지 않음
- `RESULT.md`: 결과 요약과 해석
