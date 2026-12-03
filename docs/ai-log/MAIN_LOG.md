# MAIN AI 활용 로그

> 공고문 3.3 기록 항목: 일시 / 작업 단계 / 사용 도구 / 프롬프트 요지 / AI 응답 요지 / 채택·수정·폐기 여부와 이유 / 검증 방법과 결과.
> "사용자 검토 대기"는 사용자가 아직 직접 확인하지 않았다는 뜻이다. 사용자가 확인하면 결과와 수정 내용을 채운다.

| No | 일시 | 작업 단계 | 사용 도구 | 프롬프트 요지 | AI 응답 요지 | 채택·수정·폐기 및 이유 | 검증 방법 및 결과 |
|---|---|---|---|---|---|---|---|
| M-01 | 2026-12-02 21:05~21:15 | 1단계 착수·요구분석 | Claude Code (Claude Opus 5.5), MAIN 세션 | MAIN 역할 정의서 제시 → 공고문·안내서 분석, 기존 문서 확인, 갭 분석 요청 | 공고문 6쪽·안내서 과제 10 요건 추출, 요구-산출물 추적표, 누락 사항 G-01~G-10 도출 | 사용자 검토 대기 | PDF 원문 텍스트와 대조(MAIN). 사용자 확인 미실시 |
| M-02 | 2026-12-02 21:10~21:20 | 1단계 | 동일 | (같은 요청) 기존 01~03 문서 유무 확인 | 최초 탐색에서 "없음"으로 판단해 MD 초안을 새로 작성 | **폐기** — 탐색 직후 사용자가 01~03 docx v0.1을 추가함. CODE 세션이 충돌(C-1~C-11)을 보고해 발견. docx를 기준선으로 채택하고 MD 초안 01~03과 중복 다이어그램은 삭제 | CODE_REPORT CODE-000과 docx 본문을 대조해 충돌 11건 확인 |
| M-03 | 2026-12-02 21:20~21:35 | 2단계 설계 | 동일 | 기준선 docx와 역할 정의서를 기준으로 설계 결정 정리, ④⑤·코딩 규칙 초안 작성 | DECISIONS v2(확정/제안/미확정 구분), 클래스 다이어그램(PlantUML, 6관계), SOLID 점검표(SRP·OCP 개선 2건), 패턴 3종 설명서(전후 비교), 코딩 규칙 | 사용자 검토 대기 | 문서 간 클래스명·상태값 교차 확인(MAIN). PlantUML 렌더링 **미실행**(도구 미설치). QA 독립 리뷰 예정(QA-001) |
| M-05 | 2026-12-02 21:45~21:55 | 2단계 설계 | Claude Code (Claude Opus 5.5) + PlantUML 1.2024.7 | 클래스·시퀀스·패턴 전후 다이어그램을 PNG로 렌더링 | PNG 9개 생성(class-diagram, seq-upload, seq-qna, fm/strategy/adapter before·after) | 사용자 검토 대기 | 생성 이미지를 MAIN이 열어 깨짐 없음 확인(class-diagram, seq-qna, fm-after) |
| M-06 | 2026-12-02 21:55~22:05 | 1~2단계 문서 개정 | Claude Code + python-docx, Word(PDF 변환 확인) | 사용자 기준선 02·03 docx를 DECISIONS v2에 맞춰 v0.2로 개정(원본은 archive/) | 02: 4개 문단·셀 수정 + 개정 이력 / 03: 근거 보강, 4+1 표 3셀, 그림 4·5, DB 2셀, 판정 기준, API 2셀, 10절 패턴 요약, 바닥글 v0.2 | 사용자 검토 대기 — 사용자 작성 문서를 AI가 수정한 것이므로 **사용자 확인 필수** | Word로 PDF 변환 후 페이지(02: 3쪽, 03: 7쪽) 렌더링 확인, 표·그림 깨짐 없음 |
| M-07 | 2026-12-02 22:10~22:30 | 형상관리·결함 처리 | Claude Code + git, gh | (1) git 연결 요청(Public 선택) (2) QA DOC-001~014 처리 (3) 사용자 Git 규칙 반영 | (1) .gitignore(references·application-local 제외), 비밀정보 스캔 후 초기 커밋 acfa037·Public 저장소 생성 (2) DECISIONS v3, 04·05·puml 정정, QA_TASK 회신 (3) GIT_CONVENTION.md, CLAUDE.md 8-1, 브랜치·worktree 계획 | (1) 채택 — 단, 이후 도입된 Git 규칙상 main 직접 커밋에 해당. 이력은 수정하지 않고 develop 시작점으로 사용 (2)(3) 사용자 검토 대기 | `git check-ignore`로 제외 확인, `git grep`으로 비밀번호·토큰 스캔(자리표시자만 발견). 브랜치 구성은 미실행(승인 대기) |
| M-08 | 2026-12-02 21:40~22:00 | 2단계 문서 개정·형상관리 | Claude Code + git/gh, PlantUML, python-docx, Word | (1) 사용자 Git 규칙에 따라 브랜치·worktree 구성 (2) QA 재검토 결과(DOC-002·005·010·012) 반영해 02·03 docx v0.3 | (1) develop·docs/project-design·chore/project-init·test/test-cases 생성, worktree 3개. MAIN 자기 PR 병합은 권한 검사에서 차단 → 사용자가 PR #1 직접 병합 (2) ERD를 PlantUML로 다시 그려 그림 2 교체, 표·문단 9곳 수정 | (1) 채택 (2) 사용자 검토 대기 | (1) `git worktree list`로 3개 확인, 미커밋 변경 56건 보존 확인 (2) Word PDF 변환 후 ERD 페이지·NFR 표 렌더링 확인. ERD 1차 렌더링에서 괄호 줄 누락을 발견해 수정 |
| M-04 | 2026-12-02 21:35~21:40 | 1단계 WBS·작업 지시 | 동일 | WBS 세분화, CODE·QA 작업 지시서 작성 | TASKS(WBS 5단계, 작업 ID), CODE_TASK(CODE-001~009), QA_TASK(QA-001~003) | 사용자 검토 대기 | — |
