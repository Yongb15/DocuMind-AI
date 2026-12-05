# QA-015 실행 정보 (D-96)

- 검증 대상: PR #28 fix/summary-concurrency-model, head 3aa66f6 (4cab159 DEF-005/D-98 + 3aa66f6 D-97 모델명). 베이스 baebbee
- 빌드
  - 단독: 3aa66f6 `git archive` 사본 `./gradlew build` → 테스트 122개, 실패·오류·건너뜀 0
  - 병합 확인: `git merge-tree --write-tree origin/develop 3aa66f6` → 충돌 없음(tree 5ee780f). 사본 빌드 130개 통과, `npm ci`·`npm run build` 성공
- 서버: 병합 트리 bootJar 포트 **8080**(2026-12-05 12:25:46 기동, PID 25588, Mock normal, MySQL documind), Vite **5173**(병합 트리 frontend, 기본 proxy). 기동 전 두 포트 비어 있음 확인, 점검 후 두 프로세스만 종료
  - 병합 트리로 띄운 이유: 공유 DB 스키마가 현재 develop 기준이다. SummaryService·SummaryPanel 변경은 두 사본에서 같다
- 화면: QA headless Chrome 9222의 새 탭(점검 후 닫음)
- QA 데이터: 문서 id 40~52(제목 "[QA] 동시 요약 …"), summary 행 13개(문서마다 1개). 중간에 빈 summary id는 실패한 INSERT가 소비한 auto_increment 값이다

| 파일 | 내용 |
|---|---|
| api_concurrency_result.txt | `tests/qa/api/f02_concurrency.py` 결과(동시 2건 x 10라운드, 동시 8건 x 3라운드) |
| server_log_excerpt.txt | 동시 생성 감지·Duplicate entry 로그 앞부분과 건수 |
| db_summary.txt | 문서 40~52의 summary 행 수(SELECT) |
| S-03_summary_model.png | 요약 패널 "모델: mock" 표시 |
