# CODE_LOG — CODE 세션 AI 활용 기록

> 항목: 일시 / 작업 단계 / 사용 도구 / 프롬프트 요지 / AI 응답 요지 / 채택·수정·폐기와 이유 / 검증 방법과 결과 (CLAUDE.md 8절)

## L-C01

- **일시**: 2026-12-02 21:0x
- **작업 단계**: CODE-000 개발 준비 상태 점검
- **사용 도구**: Claude Code (CODE 세션, Claude Opus 5.5)
- **프롬프트 요지**: 사용자가 CODE 역할 정의서를 주고 "개발 준비 상태만 확인하라"고 요청함. 첫 점검 뒤 "다시 읽어봐"라고 해서 재점검함.
- **AI 응답 요지**: 프로젝트 구조, 필수 문서 존재 여부, JDK·Node·Gradle·MySQL·Ollama 환경을 점검함. docx v0.1과 CLAUDE.md/DECISIONS 사이의 충돌 C-1~C-11을 찾아 `CODE_REPORT.md`에 기록함.
- **채택·수정·폐기와 이유**: 1차 보고서(문서 없음 판정)는 폐기함. 점검 직후 MAIN이 문서를 만들어 판정이 사실과 달라졌기 때문임. 1차 보고서에서 CODE가 제안했던 이름(AiProvider/Mock)과 상태값은 DECISIONS가 생겼으므로 "충돌 항목"으로 바꿔 적음.
- **검증 방법과 결과**: 환경 항목은 실제 명령을 실행해서 확인함(`java -version` 등, CODE_REPORT 6장). 문서 내용은 원문에서 추출해 대조함. 빌드와 테스트는 미실행(구현 전).

## L-C02

- **일시**: 2026-12-02 21:4x
- **작업 단계**: CODE-001 회신 검토 (설계 문서 정독, 의문점 정리)
- **사용 도구**: Claude Code (CODE 세션, Claude Opus 5.5)
- **프롬프트 요지**: MAIN이 "CODE_TASK, DECISIONS, 04·05, CODING_CONVENTION을 읽고 의문점만 CODE_REPORT에 추가하라. 코드 작성은 금지"라고 지시함.
- **AI 응답 요지**: 문서 10개를 서로 대조해서 의문점 28건을 정리함 (A-1~A-4, B-1~B-5, C-1~C-6, D-1~D-5, E-1~E-8). 이 중 CODE-002를 막는 항목은 4건임: Mock이 프롬프트에서 Chunk를 알아내는 방법, 요약/Q&A 프롬프트 구분, 요약 응답 JSON 형식, 엔티티 개수 9 vs 8.
- **채택·수정·폐기와 이유**: 모든 항목은 "제안"으로만 기록하고 MAIN의 결정을 기다림. D-3(H2 JSON 컬럼 문제)과 E-5(Spring Boot 3.5.x)는 AI가 알고 있는 지식에 기반한 판단이므로, CODE-002에서 실제로 실행해 확인하기 전까지는 미검증 상태임.
- **검증 방법과 결과**: 문서끼리 대조하는 것만 함. 코드 작성, 빌드, 테스트는 모두 미실행.

## L-C03

- **일시**: 2026-12-02 21:15~21:30
- **작업 단계**: CODE-002 개발 골격 구성
- **사용 도구**: Claude Code (CODE 세션, Claude Opus 5.5), start.spring.io(Wrapper 파일만), Maven Central·npm registry(버전 조회)
- **프롬프트 요지**: MAIN이 "사용자 승인이 났으니 CODE-002를 착수하라"고 지시함. 이어서 "DB는 application-local.yml을 우선 사용", "MySQL 준비가 끝났으니 테이블 생성을 확인하라"는 추가 지시가 옴.
- **AI 응답 요지**: Spring Boot 3.5.16 백엔드 골격을 만듦 (엔티티 8개, Repository 6개, 공통 예외, MockAiProvider, 설정). 프론트는 Vite + React + 라우터, 빈 화면 6개를 만듦. 테스트 10개를 작성함.
- **채택·수정·폐기와 이유**:
  - AI가 처음 생성한 `@Lob` 매핑은 MySQL에서 tinytext가 되어 **폐기**하고 LONGTEXT를 명시함 (MySQL 실측으로 발견)
  - Hibernate 기본값인 enum 컬럼 타입은 ERD(VARCHAR)와 달라 **수정**함
  - 테스트 프로필에서 `spring.config.import`를 비우려던 시도는 효과가 없고 오류 위험이 있어 **폐기**함. 대신 프로필 우선순위를 이용함
- **검증 방법과 결과**: `./gradlew build` 성공(테스트 10/10 통과), `npm run build` 성공, `bootRun`으로 MySQL 8.0.41 접속과 테이블 9개 생성을 실측함. 로그에 비밀번호가 없음을 검색으로 확인함.

## L-C04

- **일시**: 2026-12-02 21:30~21:40
- **작업 단계**: CODE-003 F-01 업로드·추출·분할·저장
- **사용 도구**: Claude Code (CODE 세션, Claude Opus 5.5), headless Chrome(DevTools MCP)
- **프롬프트 요지**: CODE_TASK의 CODE-003 지시와, 작업 도중 받은 DECISIONS v3(D-75 오류 코드 4종, D-77 번호 규칙) 반영 지시.
- **AI 응답 요지**: 05 설명서 구조대로 Factory Method와 PDFBox Adapter를 구현함. TextChunker, DocumentService, DocumentController, 업로드·상세 화면을 만듦. 테스트 28개를 추가해 전체 38개가 됨.
- **채택·수정·폐기와 이유**:
  - AI가 처음 만든 오류 코드 6종과 PDF 시그니처 검사는 D-75가 나온 뒤 **폐기**하고 4종으로 통합함
  - TXT의 중복 catch 블록과 BOM 상수를 정리함. 한 번은 sed 치환이 잘못 들어가 `'FEFF'`가 됐고, 이를 발견해 `0xFEFF`로 **수정**함
  - 테스트 실패 11건(생성자 모호성)을 원인 분석해 **수정**함
  - curl로 업로드한 문서의 제목이 깨진 것은 클라이언트 인코딩 문제로 판단함. 브라우저 업로드로 대조해 서버 결함이 아님을 확인함
- **검증 방법과 결과**: `./gradlew build` 38/38 통과. 브라우저로 업로드 정상 1건과 오류 1건을 실측함. 업로드 시간 로그를 확인함(415B 합계 88ms). 5MB 성능 측정은 미실행.

## L-C05

- **일시**: 2026-12-02 21:40~22:05
- **작업 단계**: Git 분리 커밋(PR #2·#3), CODE-004 F-04 분류·태그·검색
- **사용 도구**: Claude Code (CODE 세션, Claude Opus 5.5), git/gh CLI, headless Chrome(DevTools MCP)
- **프롬프트 요지**: MAIN이 커밋 분리안(chore 4개 → f01 → f04)과 CODE-004 상세 지시(D-92)를 전달함.
- **AI 응답 요지**:
  - 같은 작업 트리에 섞인 CODE-003·004 변경을 스냅숏 스테이징으로 나눠 커밋함
  - 각 브랜치 최종 커밋을 `git archive`로 따로 빌드해 확인함
  - CODE-004 API 5개, 화면 3개, 테스트 17개를 구현함
- **채택·수정·폐기와 이유**: 요약 키워드 검색을 JSON 문자열 LIKE로 하려던 안은 **폐기**함. MySQL과 H2의 JSON 직렬화 형식이 다르고, 필드명까지 일치하는 오탐이 생기기 때문임. 대신 Java에서 항목 단위로 판정함(P-3).
- **검증 방법과 결과**: 55/55 통과. MySQL에서 LIKE 이스케이프 동작을 따로 실측함(H2와 다를 수 있으므로). 브라우저로 분류·태그 등록, 중복 409, 메타 편집, 검색을 실측함.

## L-C06

- **일시**: 2026-12-03
- **작업 단계**: CODE-005 F-03 문서 기반 Q&A + 근거 검증
- **사용 도구**: Claude Code (CODE 세션, Claude Opus 5.5), headless Chrome(DevTools MCP)
- **프롬프트 요지**: CODE_TASK의 CODE-005 지시(검색 Strategy, PromptBuilder, EvidenceVerifier 판정 순서, Mock 시나리오 10종, S-04). 작업 중 MAIN이 develop 병합 2회와 DOC-001 `\r\n` 실데이터 케이스를 전달함.
- **AI 응답 요지**: 검색·프롬프트·검증·저장 흐름, Mock 시나리오, 질의응답 화면, 테스트 44개를 구현함.
- **채택·수정·폐기와 이유**:
  - Mock 구현에서 처음 쓴 `List<long[]>`는 불필요하게 복잡해서 `List<Long>`으로 **수정**함
  - QnaService 전체를 트랜잭션으로 묶는 안은 AI 호출(최대 60초) 동안 DB 연결을 점유하므로 **폐기**함
  - 테스트 기대값 2건(인용문 30자, "연차" 등장 횟수)을 AI가 직접 세다가 틀림. 계산식(substring)으로 바꾸거나 실제 값으로 **수정**함
- **검증 방법과 결과**: 99/99 통과. MySQL에서 시나리오 10종을 API로 실측했고 모두 기대 상태와 일치함(3절 표). 브라우저 S-04 확인, 콘솔 오류 0건. 검색 품질 한계(P-5)를 실측 중에 발견해 기록함.

## L-C07

- **일시**: 2026-12-03
- **작업 단계**: CODE-006 F-05 질의 이력
- **사용 도구**: Claude Code (CODE 세션, Claude Opus 5.5), headless Chrome(DevTools MCP)
- **프롬프트 요지**: CODE_TASK의 CODE-006 지시(목록·상세 API, S-05 화면, 다시 질문, null 안전).
- **AI 응답 요지**: 목록(join fetch + count 쿼리), 상세(CODE-005 응답 형식 재사용), S-05 목록·상세 화면, Pagination 컴포넌트, 테스트 6개를 구현함.
- **채택·수정·폐기와 이유**: 이력 상세를 새 DTO로 만들지 않고 CODE-005의 `QuestionAnswerResponse`를 다시 씀. CODE_TASK가 "CODE-005 응답과 같은 형식"을 요구했고, 화면도 `AnswerCard`를 그대로 쓸 수 있기 때문임.
- **검증 방법과 결과**: 105/105 통과. MySQL 목록 API를 확인함. 브라우저로 목록, 상세, 다시 질문을 확인했고 콘솔 오류 0건.
