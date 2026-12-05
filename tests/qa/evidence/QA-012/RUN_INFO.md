# QA-012 실행 정보 (D-96)

- 검증 대상: PR #17 feature/f03-search-quality
  - 빌드·실행: 6c83797 (git archive 사본)
  - 판정 기준 head: 5c3604d (MAIN 지시). 6c83797과 비교해 `backend/`·`frontend/`·`samples/` diff 0건(develop 병합 커밋만 추가)이므로 6c83797 결과를 5c3604d에 그대로 적용한다.
- 빌드: `./gradlew build` → 테스트 125개, 실패 0, 오류 0, 건너뜀 0 (JUnit XML 21개 합산)
- 서버: bootJar, 포트 **8080**, 작업 디렉터리 DocuMind-AI/backend, MySQL documind(공유), `DOCUMIND_AI_MOCK_SCENARIO=normal`
  - 기동 전 8080·5173·18080·15173 LISTEN 없음 확인. 2026-12-05 12:08:46 기동(PID 20232), 점검 후 이 프로세스만 종료
- QA가 만든 데이터: 질문 id 43~75 (모두 접두사 "［ＱＡ］"). id 43은 응답 형식 확인용 1건이고, 44~75가 `api_rank_result.txt`의 32건이다
  - 전각 "［ＱＡ］"의 토큰 "ｑａ"는 어느 Chunk에도 없다. IDF가 0이라 순위에 영향이 없다(반각 [QA]의 "qa"는 평가 문서 머리말 "QA 검증용"과 일치하므로 쓰지 않음)
- 재현 스크립트 입력: Chunk 덤프는 2026-12-03 21:51 SELECT본(36개)을 썼다. API 1순위 32건이 재현과 모두 일치했으므로 덤프 이후 Chunk 변경이 결과에 영향을 주지 않았다고 본다

| 파일 | 내용 |
|---|---|
| api_rank_result.txt | `tests/qa/api/f03_search_v2.py` 결과. API 1순위(Mock normal 인용 Chunk)와 재현 v2 1순위 대조, 수량 질문, 질문어만 있는 질문 |
| replica_v1_eval.txt / replica_v2_eval.txt | 평가 문서 4개(3·4·20·21)만 대상으로 한 재현(D-95 조건을 범위 제한으로 흉내 냄. `documind_eval` DB 실측 아님) |
| replica_v2_all.txt | 공유 DB 전체 Chunk 대상 재현 v2 |
| v1_v2_compare.txt | 문항별 v1→v2 gold 순위·1순위 변화 |
| def004_Check2.java / def004_output.txt | PR #17 jar의 클래스로 EvidenceVerifier·SummaryService 공백 비교를 직접 호출한 결과 |
