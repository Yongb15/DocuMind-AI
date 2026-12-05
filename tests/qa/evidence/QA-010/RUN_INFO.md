# QA-010 실행 정보 (D-96)

- 빌드 대상: PR #13 feature/f02-ai-summary, 커밋 389fdb9c9b6ea4ba168e4929ecbc23a8b24c4743 (git archive 사본, 118/118)
- 서버: bootJar, 포트 8080, 작업 디렉터리 DocuMind-AI/backend, MySQL documind(공유). 기동 전 8080 비어 있음 확인(스크립트가 매번 확인)

| 시나리오 | 포트 | 기동 시각 |
|---|---|---|
| broken-json | 8080 | 22:10:27 |
| exception | 8080 | 22:10:01 |
| normal | 8080 | 22:09:34 |
| summary-unknown-keyword | 8080 | 22:09:47 |
| timeout | 8080 | 22:10:13 |
| ui | 8080 | 22:11:13 |

- 화면: Vite 5173(같은 사본, 기본 proxy → 8080), QA headless Chrome 9222의 새 탭. server_ui = exception 시나리오
- QA 데이터: summary 행 id 2(문서 3 DOC-C), id 4(문서 20 DOC-B, 동시성 점검). id 3은 동시성 점검에서 INSERT가 실패하며 소비된 auto_increment 값
