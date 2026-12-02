# CODE_REPORT

## [CODE-000] 개발 준비 상태 점검

- 작성일: 2026-12-02 (21:0x에 MAIN이 `CLAUDE.md`, `DECISIONS.md`, `docs/design/00·01`을 추가한 것을 보고 다시 작성함)
- 작성: CODE 세션
- 관련 요구사항 ID: F-01 ~ F-05 (CLAUDE.md 4절)
- 결론: **개발 환경은 준비됨(Ollama 제외). 구현은 시작하지 않음.** 이유는 세 가지임.
  1. `CODE_TASK.md`(작업 지시서)가 없음
  2. 설계 문서끼리 충돌함 (2장)
  3. 핵심 설계 결정 대부분이 아직 "제안" 상태임 (D-07~D-18)

### 1. 필수 확인 문서 존재 여부

| 문서 | 상태 |
|---|---|
| CLAUDE.md | ✅ 있음 (21:06) |
| docs/management/DECISIONS.md | ✅ 있음 (D-01~D-20) |
| docs/management/PROJECT_STATUS.md | ❌ 없음 |
| docs/management/TASKS.md | ❌ 없음 (00 문서에 T-M06, T-C07 등 작업 ID만 언급됨) |
| docs/handoff/CODE_TASK.md | ❌ 없음 → **구현 시작 조건 미충족** |
| docs/handoff/DEFECTS.md | ❌ 없음 (QA 전이므로 정상) |
| 요구사항 정의서 | ⚠️ `새 폴더\02_요구사항정의서.docx`(v0.1)만 있음. `docs/design/02_*.md`는 없음 |
| 시스템 설계서 | ⚠️ `새 폴더\03_시스템설계서.docx`만 있음. `docs/design/03_*.md`는 없음 |
| 클래스 다이어그램 (04) | ❌ 없음 |
| 디자인 패턴 적용 설명서 (05) | ❌ 없음 (CLAUDE.md 5절이 `docs/design/05_디자인패턴_적용설명서.md`를 참조함) |
| docs/design/CODING_CONVENTION.md | ❌ 없음 (CLAUDE.md 7절이 참조함, 요약 규칙은 CLAUDE.md에 있음) |

### 2. 설계 문서 간 충돌 (MAIN 확인 요청)

`docs/design/00_요구사항_분석_및_갭분석.md`의 1절과 G-08에는 "01~03 .docx는 PC에서 찾지 못함 → 신규 작성"이라고 적혀 있음. 그런데 **`C:\Users\dydql\Desktop\새 폴더\`에 01·02·03 docx가 실제로 있음**(21:05 생성, "검토용 초안 v0.1"). 이 docx와 `CLAUDE.md`/`DECISIONS.md`의 내용이 다음과 같이 다름. CODE는 어느 쪽을 따를지 임의로 정하지 않음.

| # | 항목 | docx v0.1 (02·03) | CLAUDE.md / DECISIONS | 영향 |
|---|---|---|---|---|
| C-1 | AI 인터페이스 이름 | `AiProvider` / `OllamaAdapter` / Mock (역할 정의서도 같음) | `AiClient` / `OllamaAiAdapter` / `FakeAiClient` (D-07) | 클래스명과 패키지 |
| C-2 | 답변 상태 | `VERIFIED` / `NO_EVIDENCE` / `INVALID_EVIDENCE` / `AI_ERROR` | `VERIFIED` / `PARTIAL` / `NOT_FOUND` (D-13) | answer.status 값, 화면, 테스트 |
| C-3 | AI 호출 실패 | `AI_ERROR` 상태로 이력을 남김 | D-13에 해당 상태가 없음 | 실패 시 이력 저장 여부 |
| C-4 | 청크 분할 | 최대 800자, 오버랩 없음. TXT는 빈 줄 기준 문단 | 800자에 오버랩 100자(D-09) | Chunker 구현 |
| C-5 | 근거 위치 | `chunk.page`, `chunk.paragraph` (TXT는 문단 번호) | TXT는 **시작~끝 줄 번호**(D-10) | chunk 테이블 컬럼 (start_line, end_line 필요) |
| C-6 | Q&A 검색 기준 | 상위 5개, 점수 0이면 AI 호출 안 함 | "기준 점수 미만"이면 호출 안 함(CLAUDE.md 6절). 개수와 기준값이 정해지지 않음 | 검색 설정값 |
| C-7 | 업로드 크기 제한 | 값 없음 (5MB는 성능 측정 기준) | 20MB, UTF-8 TXT (D-18) | 검증 로직 |
| C-8 | 키워드 검증 | 없음. summary 테이블에 keywords_json만 있음 | AI 키워드가 원문에 있는지 검사하고, 없으면 "미확인" 표시(D-15) | 키워드별 검증 여부를 저장할 구조 필요 |
| C-9 | 문서 삭제 | 선택 기능 (필수 완료 후 검토) | 01 개요서 MD의 "문서 관리자: 문서 업로드·삭제" | 범위 |
| C-10 | 패턴 | Adapter와 파이프-필터만 언급 | Factory Method(`TextExtractorCreator`+`ExtractorRegistry`, D-08), Strategy(`SearchStrategy`), Adapter 2곳 | 패키지 구조 |
| C-11 | AI 응답 JSON | "답변 + 근거 chunk ID + 인용문"까지만 정해짐 | `{answerable, answer, citations:[{chunkId, quote}]}` (D-12) | 큰 충돌 없음. D-12를 따르면 됨 |

**CODE 제안**: DECISIONS가 더 최신이고 상세하므로, MAIN이 D-07~D-18을 확정하면서 docx v0.1을 폐기할지 갱신할지 정해 주기를 요청함. 확정 전에는 둘 중 어느 쪽 이름이나 상태값으로도 코드를 만들지 않음.

### 3. 아직 정해지지 않아 CODE_TASK에 필요한 사항

| # | 내용 | 관련 | CODE 제안 (참고용) |
|---|---|---|---|
| Q-1 | Q&A 범위가 전체 문서인지 특정 문서인지 | F-03 | `POST /api/questions`에 `documentId`를 선택 값으로 둠 |
| Q-2 | Fake 결과 표시 방법 (CLAUDE.md 6절은 "모든 AI 결과에 AI 생성 표시와 검증 상태"를 요구) | F-02, F-03 | `model` 컬럼에 `fake`를 저장하고, 화면에 "테스트용(Fake) 결과" 배지를 표시함 |
| Q-3 | 요약 실패 시 처리 (summary 테이블에 상태 컬럼 없음) | F-02 | 저장하지 않고 오류만 응답함 (재시도 가능) |
| Q-4 | API 상세: 검색 파라미터, metadata PATCH 형식(태그를 id로 보낼지 이름으로 보낼지), 공통 응답과 오류 형식 | F-04 | `GET /api/documents?q=&categoryId=&tag=`, `PATCH {categoryId, tagIds[]}` |
| Q-5 | 테스트 DB를 H2로 할지 MySQL 테스트 스키마로 할지 | 테스트 | 의존성을 줄이려면 MySQL 테스트 스키마. 단, CI나 다른 PC에서 쓰려면 H2가 편함 |
| Q-6 | 프론트 라우팅: 화면이 6개라 react-router 도입 여부 | 화면 | 도입을 제안하지만, CLAUDE.md 5절(라이브러리 임의 추가 금지)에 따라 승인 필요 |
| Q-7 | MySQL DB 이름과 계정 (사용자) | 환경 | DB `documind`, 비밀번호는 환경변수 `DB_PASSWORD`로만 받음 |

### 4. 개발 환경 점검 결과

| 항목 | 결과 | 비고 |
|---|---|---|
| Java 21 | ✅ `C:\Program Files\Java\jdk-21` (21.0.7) | 기본 `JAVA_HOME`과 PATH는 JDK 17임 → Gradle toolchain `languageVersion = 21` 또는 빌드할 때 `JAVA_HOME`을 지정해서 해결 (G-10) |
| Node.js / npm | ✅ v22.14.0 / 10.9.2 | |
| Gradle | ⚠️ 전역 설치 없음 | Wrapper 사용(CLAUDE.md 3절). `~/.gradle` 캐시 있음 |
| MySQL | ✅ 8.0.41, **서비스 `MySQL80` 실행 중**(자동 시작), 3306 포트 열려 있음 | `mysql.exe`가 PATH에 없음. 계정 정보를 모름 (00 문서의 "서비스 상태 미확인"은 이것으로 확인됨) |
| Ollama / EXAONE | ❌ 설치 안 됨, `localhost:11434` 응답 없음 | D-06 미확정. FakeAiClient로 개발 가능 |
| PlantUML / Graphviz | (MAIN 담당) | CODE 범위 아님 |
| Git | ✅ 2.48.1 | 프로젝트 폴더는 git 저장소가 아님 |

### 5. 구현에 필요한 의존성 (예상)

- **Backend**: Spring Boot 3.x — starter-web, starter-data-jpa, starter-validation, mysql-connector-j(runtime), `org.apache.pdfbox:pdfbox` 3.x, starter-test(JUnit 5). Ollama 호출은 Spring `RestClient`로 하고 AI 라이브러리는 추가하지 않음. JSON은 Boot에 포함된 Jackson을 사용함.
- **Frontend**: react, react-dom, vite, @vitejs/plugin-react (+ Q-6에 따라 react-router).
- 이 밖의 라이브러리(Lombok, MapStruct, Swagger 등)는 추가하지 않음. 필요하면 제안으로 올림.

### 6. 실행한 명령어

- 구조와 문서 확인: `ls`, `find` (바탕화면 아래 5단계 깊이까지). docx 3개는 Python 표준 라이브러리(zipfile, xml)로 본문, 표, 그림 4개(유스케이스, 아키텍처, ERD, 화면 흐름)를 추출해서 읽음
- 환경 확인: `java -version`, `jdk-21\bin\java.exe -version`, `node -v`, `npm -v`, `gradle -v`, `mysql.exe --version`, `Get-Service *mysql*`, `Get-NetTCPConnection -LocalPort 3306`, Ollama 실행 파일 경로와 `http://localhost:11434/api/tags` 확인, `git --version`
- 빌드와 테스트: **미실행** (구현 전)

### 7. 미해결 문제

- `CODE_TASK.md` 없음, D-07~D-18이 "제안" 상태
- 2장의 C-1~C-10 충돌
- 3장의 Q-1~Q-7
- `references/` PDF 2개를 CODE 세션에서 읽지 못함 (PDF 추출 도구가 없음). MAIN의 00 문서 요약으로 대신함

### 8. QA 확인 사항

- 해당 없음 (구현 산출물 없음)

### 9. 다음 단계

- MAIN이 충돌 정리, `CODE_TASK.md` 작성, 사용자의 개발 시작 요청까지 마치면 **단계 1(개발 환경 초기화)**부터 시작함: backend는 Spring Boot + Gradle Wrapper(Java 21 toolchain), frontend는 Vite + React, MySQL 연결, 공통 응답과 예외 처리, 환경설정. 끝나면 CLAUDE.md 9절의 명령어를 채울 수 있게 보고함.

---

## [CODE-001] 회신 검토 및 의문점 (코드 작성 없음)

- 작성일: 2026-12-02
- 읽은 문서: `CODE_TASK.md`, `DECISIONS.md` v2, `04_클래스다이어그램_SOLID점검표.md`, `class-diagram.puml`, `05_디자인패턴_적용설명서.md`, `CODING_CONVENTION.md`, `TASKS.md`, `PROJECT_STATUS.md`, `README.md`, `CLAUDE.md`(개정판)
- 결론: CODE-000의 C-1~C-11과 Q-1~Q-7은 모두 회신을 받았고, 문서끼리 남은 충돌은 없음. 아래 의문점 중 **[CODE-002 차단]** 표시 항목은 골격 작업 전에 답이 필요함. 나머지는 해당 기능을 구현하기 전까지 답이 오면 됨.
- 코드 작성 여부: **작성하지 않음** (CODE-002 착수 조건 미충족: PROJECT_STATUS "미승인", D-73 계정 미제공)

### 1. AI 입출력 계약 (MockAiProvider 관련)

| # | 의문점 | 근거 | CODE 제안 |
|---|---|---|---|
| A-1 **[CODE-002 차단]** | `AiProvider.generate(prompt)`는 **문자열 하나만** 받음. 그런데 CODE_TASK는 Mock이 "첫 번째 후보 Chunk의 앞 30자를 quote로 반환"하라고 함. Mock이 후보 Chunk의 id와 원문을 알려면 프롬프트를 해석하는 수밖에 없음 | 04 ISP(메서드 2개), CODE_TASK CODE-002 | 인터페이스는 바꾸지 않고 `PromptBuilder`가 정해진 표식으로 Chunk를 넣음 (예: `[CHUNK id=12]` … `[/CHUNK]`). Mock은 이 표식만 해석함. 표식 형식은 `PromptBuilder`의 상수로 두고 Mock과 공유함 |
| A-2 **[CODE-002 차단]** | Mock 하나가 요약과 Q&A 두 종류의 프롬프트를 받는데, **어느 쪽인지 구분할 방법**이 정해지지 않음 | 04 ISP, D-40 | 프롬프트 첫 줄에 `[TASK=QNA]` 또는 `[TASK=SUMMARY]` 표식을 넣음. 실제 모델에게는 의미 없는 줄이지만 해가 없음 |
| A-3 **[CODE-002 차단]** | **요약 AI의 응답 JSON 형식**이 정해지지 않음 (D-33은 Q&A 형식만 정함) | D-40~D-43 | `{"summary": string, "keywords": [string]}`. 키워드 개수는 5개 (상수) |
| A-4 | AI 응답이 `answerable=true`인데 `answer`가 빈 문자열이면 어떤 상태로 판정할지 | D-34 | `AI_ERROR`(형식 오류로 취급). EvidenceVerifier 테스트 케이스에 추가함 |

### 2. 답변과 이력 저장 규칙 (F-03, F-05)

| # | 의문점 | 근거 | CODE 제안 |
|---|---|---|---|
| B-1 | `answer.text`가 NOT NULL인데 상태별로 무엇을 저장할지 정해지지 않음. AI를 부르지 않은 `NO_EVIDENCE`, AI 원문이 있는 `INVALID_EVIDENCE`, 응답이 없는 `AI_ERROR`가 각각 다름 | 03 docx 5절, D-34·36 | VERIFIED는 AI 답변을 저장함. NO_EVIDENCE와 AI_ERROR는 안내 문구를 저장함. INVALID_EVIDENCE는 **AI 원문을 저장하되 API 응답과 화면에서는 숨김** (감사·평가용). `model`은 AI를 부르지 않았으면 NULL |
| B-2 | INVALID_EVIDENCE일 때 `answer_evidence`에 무엇을 남길지. 존재하지 않는 chunkId를 그대로 저장하면 **FK 위반**이 됨 | D-34, ERD | 검색 후보에 포함된 chunkId만 저장함. 근거 목록은 VERIFIED일 때만 화면에 보여 줌 |
| B-3 | 잘못된 요청도 이력에 저장하는지. 예: 질문이 비어 있음(400), 없는 documentId(404) | D-36 "모든 질의" | 저장하지 않음. D-36의 "모든 질의"는 정상적으로 접수된 질의로 해석함. 질문 최대 길이는 1,000자(상수) |
| B-4 | Q&A에서 AI가 실패하면 HTTP 상태를 무엇으로 줄지 | D-34·36 | **200 + `status: AI_ERROR`** (이력에 저장되는 정상 결과로 취급). 반면 요약 실패는 D-41에 따라 오류 응답(502, 시간 초과는 504) |
| B-5 | 이력 조회 API의 형식이 없음. 04의 `history(documentId, page): Page<…>`에 대응하는 파라미터와 응답 구조가 정해지지 않음 | 04 클래스 다이어그램 | `GET /api/questions?documentId=&page=0&size=20`, 최신순. 응답은 Spring `Page`를 그대로 직렬화하지 않고 `{items, page, size, totalElements}` DTO로 줌 (Spring Data 3.3 이상은 PageImpl 직렬화 경고가 나옴) |

### 3. 문서 처리 (F-01)

| # | 의문점 | 근거 | CODE 제안 |
|---|---|---|---|
| C-1 | **800자를 넘는 문단이나 페이지를 어디서 자를지.** 아무 데서나 자르면 단어가 잘리고, AI가 경계를 걸친 quote를 내면 INVALID_EVIDENCE가 늘어남 | D-22 | 800자 안에서 마지막 문장 끝(`.`, `?`, `!`, `다.`)이나 공백을 찾아 자름. 없으면 800자에서 강제로 자름. 짧은 문단끼리는 합치지 않음 (`paragraph` 컬럼이 문단 하나만 가리키므로) |
| C-2 | **UTF-8이 아닌 TXT** 처리. Windows 메모장의 한글 파일은 CP949인 경우가 흔함 | D-20(UTF-8 제안) | 엄격하게 디코딩해서 실패하면 `INVALID_ENCODING`(400) 오류로 거부함. 메시지에 "UTF-8로 저장해 주세요"를 넣음. BOM은 제거함. 자동 판별은 하지 않음 (라이브러리가 필요함) |
| C-3 | **내용 검사** 범위. 03 docx NFR-03은 "확장자·내용·크기 검사"인데 DECISIONS에는 확장자와 크기만 있음 | 03 docx 2절 | PDF는 파일 앞부분이 `%PDF-`인지 확인함. TXT는 C-2의 디코딩 검증으로 대신함. 확장자는 대소문자를 구분하지 않음 |
| C-4 | 업로드 요청의 필드가 정해지지 않음. 04 `upload(file, command)`의 command 내용이 없음 | 03 API, 04 | multipart로 `file`(필수), `title`(선택, 없으면 확장자를 뺀 파일명), `categoryId`(선택), `tagIds`(선택) |
| C-5 | 20MB를 넘는 업로드는 Tomcat이 연결을 끊어서 프론트가 JSON 오류를 받지 못할 수 있음 | D-21 | `max-request-size`와 `server.tomcat.max-swallow-size`를 함께 설정하고 `FILE_TOO_LARGE`(413)로 응답함. 프론트도 전송 전에 크기를 확인함 |
| C-6 | NFR-02(5초) 측정 방법. QA가 측정하려면 추출과 저장 시간이 필요함 | D-61 | `DocumentService`에서 추출·분할·저장에 걸린 ms를 INFO 로그로 남김 (라이브러리 추가 없음) |

### 4. 검색·요약 (F-02, F-04)

| # | 의문점 | 근거 | CODE 제안 |
|---|---|---|---|
| D-1 | 점수 계산 방식. "토큰별 등장 횟수 합"을 Chunk 원문 안의 **부분 문자열 출현 횟수**로 세는지, Chunk도 토큰으로 나눠 비교하는지 | D-31 | 부분 문자열 출현 횟수로 셈. Chunk 쪽 조사(예: "규정은")도 걸리기 때문임. 대소문자는 구분하지 않음 |
| D-2 | 문서 검색 D-37의 "요약 키워드 대상"은 `keywords_json`(JSON) 컬럼을 검색해야 함. MySQL의 `JSON_SEARCH`는 H2 테스트(D-71)에서 동작하지 않음 | D-37, D-71 | JPQL로 `title LIKE` OR `keywordsJson LIKE`를 씀. 컬럼을 문자열로 비교해서 MySQL과 H2 모두에서 동작함 |
| D-3 | `keywords_json`의 **매핑 방식**. 클래스 다이어그램은 `String`인데 DB 타입은 JSON임. H2는 JSON 컬럼에 문자열을 넣으면 따옴표로 감싸 저장하는 문제가 있음 | ERD, 04 | 엔티티에서 `@JdbcTypeCode(SqlTypes.JSON)`으로 `List<KeywordItem>`을 매핑함 (Hibernate 기본 기능, 라이브러리 추가 없음). 이렇게 하면 04 다이어그램의 `keywordsJson : String`과 달라지므로 T-M11에서 반영 요청함. D-2의 LIKE 방식이 이 매핑에서도 되는지는 CODE-004에서 확인하고 보고함 |
| D-4 | 요약 입력 최대 길이(D-43, 6,000자)의 설정 키가 CODE_TASK의 yml 목록에 없음 | D-43 | `documind.summary.max-input-length=6000`을 추가함 |
| D-5 | 키워드 원문 대조(D-42)가 CODE-007에서 필수인지. D-42는 "선택 우선순위"인데 CODE_TASK CODE-007은 필수 단위 테스트에 넣음 | D-42, CODE-007 | CODE-007에서 구현함 (대소문자 무시, 공백 정규화 후 문서 전체 Chunk에서 부분 문자열 검사) |

### 5. 골격·공통 (CODE-002)

| # | 의문점 | 근거 | CODE 제안 |
|---|---|---|---|
| E-1 **[CODE-002 차단]** | **엔티티 개수**: CODE_TASK는 "JPA 엔티티 9개"라고 함. 9는 테이블 수이고, 04 다이어그램은 `Document o-- Tag`(다대다)로만 그리고 DocumentTag 클래스가 없음 | CODE_TASK, 04 | `@ManyToMany` + `@JoinTable(name = "document_tag")`를 씀 → **엔티티 8개 + 조인 테이블 1개 = 테이블 9개**. 다이어그램과 일치함 |
| E-2 | 04의 repository 패키지에는 Document, Chunk, Question 3개만 있음. 실제로는 Category, Tag, Summary Repository도 필요함 | 04 "핵심만" | 추가함 (새 추상화가 아니라 엔티티별 저장소임). T-M11에서 반영 요청함 |
| E-3 | `ErrorCode` 목록과 HTTP 상태 매핑이 정해지지 않음 | CODE_TASK, CONVENTION | `UNSUPPORTED_FILE_TYPE` 400, `INVALID_FILE_CONTENT` 400, `INVALID_ENCODING` 400, `EMPTY_FILE` 400, `TEXT_NOT_EXTRACTED` 422, `FILE_TOO_LARGE` 413, `DOCUMENT_NOT_FOUND`·`CATEGORY_NOT_FOUND`·`TAG_NOT_FOUND`·`QUESTION_NOT_FOUND` 404, `DUPLICATE_NAME` 409, `INVALID_REQUEST` 400, `AI_ERROR` 502, `AI_TIMEOUT` 504, `INTERNAL_ERROR` 500 |
| E-4 | 포트와 프론트→백엔드 연결 방식 | — | 백엔드 8080, 프론트 5173. 개발할 때는 **Vite proxy**로 `/api`를 8080에 넘김 → 백엔드 CORS 설정이 필요 없음 |
| E-5 | Spring Boot "3.x"의 구체 버전 | D-02 | 착수 시점의 **3.5.x 최신 패치**를 씀 (4.x는 CLAUDE.md의 "3.x"와 맞지 않아 쓰지 않음). 확정한 버전은 REPORT에 기록함 |
| E-6 | 전역 Gradle이 없어서 Wrapper를 생성할 방법 | D-02, D-70 | start.spring.io에서 프로젝트를 내려받아 Wrapper를 포함함 (외부로 보내는 정보 없음). Gradle은 기본 JDK 17로 실행하고, 컴파일은 toolchain으로 JDK 21을 자동 감지해서 씀 (`C:\Program Files\Java\jdk-21`) |
| E-7 | `ddl-auto` 설정 | CONVENTION 4절 | MySQL(dev)은 `update`, 테스트(H2)는 `create-drop`. `./gradlew build`는 DB 환경변수가 **없어도** 통과해야 함 (CLAUDE.md 6절) → 테스트는 H2 설정만 씀 |
| E-8 | 프론트 기본 페이지 경로 | CODE_TASK 화면 6개 | `/`(목록·검색), `/documents/new`, `/documents/:id`, `/qna`(`?documentId=` 선택), `/history`, `/catalog`(분류·태그) |

### 6. 실행한 명령어

- 문서 열람만 함 (`find`로 파일 목록 확인, 문서 10개 읽기). 빌드와 테스트는 **미실행**

### 7. 다음 단계

- MAIN이 **A-1·A-2·A-3·E-1**(CODE-002 차단 항목)에 회신하고, 사용자가 착수를 승인하고(`PROJECT_STATUS`), DB 계정 환경변수를 설정하면 CODE-002를 시작함.
- 나머지 의문점은 회신이 없으면, CODE_TASK의 "제안 상태 항목 처리 원칙"에 따라 **위 CODE 제안을 기본값으로 구현하되 설정이나 상수로 분리함**. 해당 기능 구현 전에 MAIN에 다시 확인함.
