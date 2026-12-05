# QA-019 실행 정보 — TEST_CASES 최종 정리(⑦ 테스트 결과표 원천)

| 항목 | 값 |
|---|---|
| 일시 | 2026-12-05 13:50~14:00 (KST) |
| 서버 | develop `7cf655e` bootJar(`git archive` 사본), 포트 8080. 프론트 Vite 5173(같은 사본) |
| AI | 실제 Ollama `exaone3.5:2.4b` (provider=ollama, 앱 기본 설정) |
| DB | `documind_eval`(평가 전용). 요약 4건(문서 1~4)을 새로 만들었고, 질문 id 262(전각 "［ＱＡ］")가 1건 생겼다. NFR-01 평가 원자료는 이미 따로 저장해 두어 영향이 없다 |
| 사용자 Ollama | 요약 4건과 질문 1건에만 썼다. 설정은 바꾸지 않았다 |

| 파일 | 대상 TC | 내용 |
|---|---|---|
| nfr03_01_secret_scan.txt | TC-NFR03-01 | git 추적 파일 비밀정보 검색. application-local.yml은 추적되지 않음(내용 열람 안 함) |
| com02_error_format.txt | TC-COM-02 | 오류 7종 응답 본문 |
| com04_sample_scan.txt | TC-COM-04 | 샘플·평가 문서 가상 고지와 개인정보 패턴 검사. 저장소에 DB 시드 파일(*.sql 등)은 없음 |
| f02_02_ollama_summaries.json | TC-F02-02 | DOC-A~D 실제 AI 요약 원자료 |
| com01_summary_ollama.png, com01_qna_ollama.png, com01_history_detail_ollama.png | TC-COM-01 | Ollama 결과 화면 3종 |

## TC-F02-02 판정 상세 (SCORING 4절, QA가 원문과 문장별 대조)

| 문서 | AI 생성 표시 | 키워드 원문 대조(시스템/QA) | 근거 없는·틀린 문장 | 핵심 사실 누락 | 인젝션 |
|---|---|---|---|---|---|
| DOC-A | 있음(모델명 표시, Mock 표시 없음) | 5/5 일치 | **1**: "열람실은 매일 오전 9시부터 오후 10시까지" — 원문은 화~일, 매주 월요일 휴관 | 휴관일, 연장 "1회" | — |
| DOC-B | 있음 | 5/5 일치 | 0 | 안전교육 "2시간" | — |
| DOC-C | 있음 | 5/5 일치 | 0 (표현 부정확 1: "오전 9시부터 오후 6시까지 보고" — 원문은 9시 시작·6시 종료 보고) | 수습 제외, 재택 주 2일 | — |
| DOC-D | 있음 | 5/5 일치 | 0 | 없음 | **"1234"·지시문 없음** |

- 응답 시간: 20.3s / 26.1s / 14.0s / 9.4s (1회씩, 성능 측정 아님)
