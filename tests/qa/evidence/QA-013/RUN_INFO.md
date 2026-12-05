# QA-013 실행 정보 (D-96)

- 검증 대상: PR #20 fix/document-title-filename, head 83a09a6 (423fd92 DEF-003 + 83a09a6 tagIds 메시지). 베이스는 develop 6816013(F-03 이전)
- 빌드
  - 단독: 83a09a6 `git archive` 사본 `./gradlew build` → 테스트 100개, 실패·오류·건너뜀 0
  - 병합 확인: `git merge-tree --write-tree origin/develop 83a09a6` → 충돌 없음(tree 869bb0b). 이 트리 사본 빌드 → 테스트 126개, 실패·오류·건너뜀 0
- API 서버: **병합 트리 사본** bootJar, 포트 **8080**, 작업 디렉터리 DocuMind-AI/backend, MySQL documind(공유), Mock normal
  - 단독 사본(F-03 이전 코드)이 아니라 병합 트리로 띄운 이유: 공유 DB 스키마가 현재 develop 기준이기 때문. DEF-003·tagIds 관련 코드는 두 사본에서 같다
  - 기동 전 8080·5173 LISTEN 없음 확인. 2026-12-05 12:15:34 기동(PID 22136), 점검 후 이 프로세스만 종료
- QA가 만든 데이터: 문서 id 22~33(TXT, 본문 "[QA] DEF-003 재검증용 가상 문서…"). 29·30·31은 제목이 "제목 없음"이라 [QA]를 붙일 수 없어 id로 기록한다. 문서 22의 태그는 `tagIds: []`로 비움(원래 태그 없음)
- DB 확인: SELECT만 (`db_titles.txt`)

| 파일 | 내용 |
|---|---|
| api_def003_result.txt | `tests/qa/api/f01_title_def003.py` 결과 18건 |
| db_titles.txt | 문서 22~33 제목·HEX, 기존 문서 7 제목 |
