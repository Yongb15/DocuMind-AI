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

---

## [CODE-002] 개발 골격 구성 — 완료 (T-C01)

- 작성일: 2026-12-02
- 관련 ID: D-02, D-10~D-12, D-21, D-22, D-30, D-43, D-51~D-53, D-70~D-74, NFR-03, NFR-04
- 착수 근거: PROJECT_STATUS 2절 "CODE-002 착수 승인: 승인", CODE_TASK CODE-002(갱신본)
- 결과: **완료 기준 모두 충족.** 백엔드 `./gradlew build`(테스트 포함, H2) 성공, 프론트 `npm run build` 성공. 추가로 MySQL 연결과 테이블 생성도 확인함.

### 1. 확정한 버전과 명령어 (CLAUDE.md 9절 반영용)

| 항목 | 값 |
|---|---|
| Spring Boot | **3.5.16** (3.x 최신 패치). start.spring.io는 현재 4.x만 제공해서, Wrapper만 내려받고 `build.gradle`은 직접 작성함 |
| Gradle Wrapper | 8.14.8 (`./gradlew wrapper --gradle-version 8.14.8`로 다시 생성). 실행 JVM은 기본 JDK 17, 컴파일과 테스트는 toolchain이 JDK 21(`C:\Program Files\Java\jdk-21`)을 자동 감지함 |
| PDFBox | 3.0.7 |
| Frontend | react 19.3.1, react-router-dom 7.18.7, vite 8.4.1, @vitejs/plugin-react 6.3.1 |
| **Backend 빌드·테스트** | `cd backend` → `./gradlew build` (Windows CMD는 `gradlew.bat build`). 테스트는 Gradle 설정으로 항상 `test` 프로필(H2)에서 돌아서 DB 계정이 없어도 통과함 |
| **Backend 실행** | `cd backend` → `./gradlew bootRun` → http://localhost:8080 . DB 계정은 `backend/application-local.yml`(사용자 작성)에서 먼저 읽고, 없으면 환경변수 `DB_USERNAME`/`DB_PASSWORD`를 씀 |
| **Frontend 실행** | `cd frontend` → `npm install` → `npm run dev` → http://localhost:5173 (`/api`는 8080으로 proxy) |
| Frontend 빌드 | `npm run build` → `frontend/dist/` |

### 2. 구현 내용

- **패키지**(D-11): `com.documind.{controller, service, domain, repository, ai, extraction, search, dto, config, exception}`. 아직 클래스가 없는 패키지 4개는 역할 설명용 `package-info.java`만 둠.
- **설정**: `application.yml`
  - `spring.config.import: optional:file:./application-local.yml`(D-73), DB 접속은 `${DB_USERNAME}`/`${DB_PASSWORD}`, `ddl-auto: update`, `open-in-view: false`
  - multipart 20MB, `server.tomcat.max-swallow-size: -1` (C-5: 한도를 넘는 업로드에도 JSON 오류로 응답하기 위함)
  - `documind.*`: upload.max-file-size=20MB, chunk.max-length=800, search.top-k=5, summary.max-input-length=6000, ai.provider=mock, ai.model(비어 있음, D-50), ai.base-url, ai.timeout=60s. 값은 `DocuMindProperties`(record + `@Validated`)로 바인딩함
  - 테스트용 `application-test.yml`: H2 MySQL 모드, `create-drop`
  - `application-local.yml.example`: `documind` / `CHANGE_ME` 자리표시자 (MAIN 요청에 따라 root/1234에서 바꿈)
- **공통 예외**: `DocuMindException` + `ErrorCode`(15종, CODE-001 E-3 제안 + `INTERNAL_ERROR`) + `GlobalExceptionHandler`(`@RestControllerAdvice`) → `{code, message}`. 업로드 크기 초과, 검증 실패, 잘못된 JSON 같은 Spring 예외도 같은 형식으로 응답함.
- **AI**(D-12):
  - `AiProvider`(`generate(prompt)`, `modelName()`), `AiProviderException`
  - `MockAiProvider`: `documind.ai.provider=mock`이거나 설정이 없을 때 등록됨. Q&A는 첫 번째 후보 Chunk의 앞 30자를 quote로, 요약은 본문 앞 100자와 빈도 상위 5개 단어를 돌려줌. 결과에는 `[Mock]` 접두사, `modelName()="mock"`
  - `PromptMarkers`: `[TASK=QNA]`/`[TASK=SUMMARY]`, `[CHUNK id=N]…[/CHUNK]`, `[TEXT]…[/TEXT]` (A-1·A-2 제안을 기본값으로 적용)
- **도메인**(E-1 제안을 기본값으로 적용): 엔티티 **8개**(Category, Tag, Document, Chunk, Summary, Question, Answer, AnswerEvidence) + `document_tag` 조인 테이블(`@ManyToMany`) = **테이블 9개**. `question.document_id`(NULL 허용, D-32) 추가함. `FileType`, `AnswerStatus`(4종) enum, `KeywordItem` record(D-42).
  - 관계는 04 다이어그램을 따름. 구성(Composition): Document→Chunk, Question→Answer→AnswerEvidence(cascade + orphanRemoval). 집합(Aggregation): Category·Tag는 cascade하지 않음.
  - `summary.keywords_json`은 `@JdbcTypeCode(SqlTypes.JSON) List<KeywordItem>`으로 매핑함 (D-3 제안)
- **Repository**: Category, Tag, Document, Chunk, Summary, Question (E-2)
- **Frontend**: Vite + React(JS) + react-router-dom. `src/{pages, components, api}`.
  - 라우트 6개(E-8): `/`, `/documents/new`, `/documents/:id`, `/qna`, `/history`, `/catalog` + 404 페이지. 지금은 빈 화면이며 "CODE-00x에서 구현 예정"이라고 표시함
  - `api/client.js`: fetch 래퍼 1개. 백엔드의 `{code, message}`를 `ApiError`로 바꾸고, 네트워크 오류는 따로 안내함
  - Vite proxy `/api` → 8080 (E-4)

### 3. 자체 발견 결함과 수정 (QA 확인 요청)

| # | 결함 | 발견 경위 | 수정 |
|---|---|---|---|
| F-1 | `@Lob String`이 **MySQL에서 `tinytext`(최대 255바이트)**로 생성됨 → 800자 청크, 요약, 답변 본문이 저장되지 않음. H2에서는 `clob`이라 테스트를 통과해서 드러나지 않았음 | MySQL로 앱을 기동한 DDL 로그 | `chunk.text`, `summary.text`, `answer.text`에 `columnDefinition = "LONGTEXT"`를 명시함 (ERD와 같음). 회귀 테스트(5,000자 저장)를 추가함. 이미 만들어진 MySQL 테이블은 `update`로 바뀌지 않아서 **1회 `ddl-auto=create`로 다시 만듦** (2분 전 이 작업으로 막 생성된 빈 테이블 9개만 대상) |
| F-2 | `@Enumerated(STRING)`이 DB의 `enum(...)` 타입으로 생성됨 (ERD는 VARCHAR) | H2 DDL 로그 | `@JdbcTypeCode(SqlTypes.VARCHAR)`를 붙여 `file_type varchar(10)`, `status varchar(30)`으로 맞춤 |

### 4. 실제 빌드·테스트 결과

- `./gradlew build`: **BUILD SUCCESSFUL**. 테스트 **10개 전부 통과** (실패 0, 건너뜀 0)
  - `DocuMindApplicationTests` 1개: 컨텍스트 로드, 기본 설정에서 MockAiProvider가 주입되는지
  - `MockAiProviderTest` 4개: Q&A 인용 30자, Chunk가 없으면 answerable=false, 요약 키워드, 표식이 없으면 예외
  - `DomainMappingTest` 5개: 문서·조각·분류·태그 저장, 5,000자 조각 저장, 키워드 JSON 저장 후 조회, 질문→답변→근거 cascade, NULL 허용 컬럼
- `npm run build`: **성공** (JS 260.58 kB, gzip 82.87 kB)
- **MySQL 연결 확인**: `./gradlew bootRun`. 접속 정보는 사용자가 작성한 `application-local.yml`에서 읽음. CODE는 이 파일을 열거나 수정하지 않았고, 실행 로그에서 "password"를 검색해 0건임을 확인함.
  - MySQL 8.0.41에 접속 성공, `Started DocuMindApplication in 6.057 seconds`
  - **`documind` DB에 생성된 테이블 9개**: `answer`, `answer_evidence`, `category`, `chunk`, `document`, `document_tag`, `question`, `summary`, `tag`
  - 주요 컬럼 타입: `chunk.text`·`summary.text`·`answer.text` LONGTEXT, `question.text`·`answer_evidence.quote` TEXT, `summary.keywords_json` JSON, `document.file_type` varchar(10), `answer.status` varchar(30)
  - FK 9개, UNIQUE 5개(category.name, tag.name, chunk(document_id, sequence), summary.document_id, answer.question_id)
  - 다시 기동해 보니 스키마 변경 SQL이 0건이었음 (`update` 상태에서 안정적)
  - `GET /api/nothing` → `404 {"code":"NOT_FOUND","message":"요청한 경로를 찾을 수 없습니다."}`. 공통 오류 형식이 동작함

### 5. 설계와 달라진 점 / 04 다이어그램 갱신 요청 (T-M11)

- 엔티티 8개 + 조인 테이블 (CODE_TASK의 "엔티티 9개" 대신. E-1 제안)
- `Summary.keywordsJson : String` → `keywords : List<KeywordItem>` (D-3)
- 다이어그램에 없던 클래스를 추가함: `ai.PromptMarkers`(A-1·A-2), `ai.AiProviderException`(04 LSP 절에는 언급됨), `domain.KeywordItem`, `config.DocuMindProperties`, `exception.*`, `dto.ErrorResponse`, Repository 3개(Category, Tag, Summary)

### 6. 미해결 / 주의 사항

- Spring Boot 3.5의 공식 OSS 지원 기간이 끝났는지는 확인하지 못함. CLAUDE.md가 "3.x"로 확정했으므로 그대로 따름. 4.x로 바꿀지는 MAIN이 판단할 사항.
- `application-local.yml.example`이 한때 `root`/`1234`로 바뀌어 있었음 (CODE가 바꾼 것이 아님). 지금은 자리표시자로 되돌림. 실제 비밀번호가 example에 들어갔던 것이라면 비밀번호를 바꾸는 것이 안전함. `application-local.yml`이 저장소와 제출 ZIP에서 빠지는지는 T-M15에서 확인 바람.
- **운영 주의**: 백그라운드에서 `./gradlew bootRun`을 실행한 뒤 Gradle만 종료하면 java 프로세스가 남아 8080 포트를 계속 잡고 있음. 실제로 겪었고 해당 PID를 종료함. QA가 앱을 실행할 때도 같은 문제가 생길 수 있음.

### 7. QA 확인 사항

- `./gradlew build`가 DB 계정 없이 통과하는지 (NFR-04, CLAUDE.md 6절)
- 공통 오류 응답 형식 `{code, message}`
- MySQL 스키마가 03 ERD와 일치하는지 (4절의 컬럼 타입과 제약)
- 프론트 라우트 6개로 화면이 이동되는지 (빈 화면)

### 8. [CODE-002 검토 결과] 회신 — ddl-auto

- `ddl-auto=create`는 F-1 수정 후 **한 번만** 썼음. 그것도 `application.yml`을 고치지 않고 실행 인자(`--spring.jpa.hibernate.ddl-auto=create`)로만 줌.
- `application.yml`은 처음부터 지금까지 `ddl-auto: update`이며, 확인한 시점은 2026-12-02 CODE-003 완료 시점임 (14번째 줄). 이후 기동은 모두 `update`로 했고, 스키마 변경 SQL은 0건이었음.
- 앞으로 `create`는 쓰지 않음.

---

## [CODE-003] F-01 문서 업로드·추출·분할·저장 — 완료 (T-C02)

- 작성일: 2026-12-02
- 관련 ID: F-01-01, F-01-02, F-01-03, NFR-02, NFR-03, D-13, D-20~D-23, **D-75, D-77**(DECISIONS v3), 05 설명서 1·3절
- 결과: `./gradlew build` 성공. 테스트 **38개 전부 통과** (실패 0). `npm run build` 성공. MySQL 위에서 브라우저로 업로드와 상세 조회를 실측 확인함.

### 1. 구현 내용

**백엔드 — 추출 계층 (`extraction`, Factory Method + Adapter)**

| 05 설명서 역할 | 클래스 |
|---|---|
| Product | `TextExtractor` (interface) |
| ConcreteProduct (+ PDFBox Adapter) | `PdfTextExtractor`: PDFBox `Loader`와 `PDFTextStripper`를 페이지 단위로 감쌈. `TxtTextExtractor`: UTF-8 엄격 디코딩, BOM 제거, 빈 줄 기준 문단 |
| Creator | `TextExtractorCreator` (abstract). `createExtractor()`가 팩토리 메서드이고, 공통 흐름 `extract()`가 빈 텍스트를 거부함 |
| ConcreteCreator | `PdfExtractorCreator`, `TxtExtractorCreator` (`@Component`) |
| 보조 | `ExtractorCreatorRegistry`: Creator 빈 목록 → `EnumMap`. 같은 형식이 두 번 등록되면 기동 실패 |

- 값 객체: `ExtractedText`, `TextSegment`(page 또는 paragraph), `ChunkDraft`
- `TextChunker`: 단위별로 최대 800자(설정값)씩 나눔. 오버랩 없음. 앞쪽 절반이 지난 뒤 **문장 끝 → 공백 → 강제** 순으로 자를 위치를 찾음 (CODE-001 C-1). 서로게이트 쌍은 쪼개지 않음. 순번은 문서 전체에서 1부터 이어짐.

**백엔드 — 서비스와 API**

- `DocumentService.upload()`: 형식·빈 파일·크기 검증 → 분류·태그 조회 → 추출 → 분할 → 한 트랜잭션에서 저장. 추출, 분할·저장, 합계 시간(ms)을 INFO 로그로 남김 (NFR-02 측정용).
- `DocumentService.getDetail()`: 문서 상세와 조각을 순번대로 돌려줌.
- 제목: 입력값을 trim해서 씀. 비어 있으면 확장자를 뺀 파일명. 255자를 넘으면 자름.
- API:
  - `POST /api/documents` (multipart: `file` 필수, `title`·`categoryId`·`tagIds` 선택) → **201** + `Location`
  - `GET /api/documents/{id}`
- DTO: `DocumentUploadCommand`, `DocumentResponse`, `DocumentDetailResponse`, `ChunkResponse`, `NamedItemResponse`

**D-75 적용 — 업로드 오류 코드 4종**

| 코드 | HTTP | 발생 조건 |
|---|---|---|
| `UNSUPPORTED_FILE_TYPE` | 400 | 확장자가 pdf·txt가 아님 (대소문자 무시) |
| `FILE_TOO_LARGE` | 413 | 20MB **초과**. 정확히 20MB는 허용. 서비스 검사 + multipart 한도 |
| `EMPTY_DOCUMENT` | 400 | 0바이트, 공백만 있음, 텍스트가 없는 PDF(스캔) |
| `UNREADABLE_FILE` | 400 | PDFBox 파싱 실패(손상·위장 PDF·암호), UTF-8이 아닌 TXT |

- CODE-002에 있던 `INVALID_FILE_CONTENT`, `INVALID_ENCODING`, `EMPTY_FILE`, `TEXT_NOT_EXTRACTED`는 **삭제**함.
- PDF 시그니처 검사도 D-75에 따라 넣지 않음 (파싱 성공 여부로 판단).
- 이 밖에 쓰는 코드: 업로드 시 `CATEGORY_NOT_FOUND`·`TAG_NOT_FOUND` 404(문서는 저장되지 않음), 상세 조회 `DOCUMENT_NOT_FOUND` 404, `file` 파트 누락 `INVALID_REQUEST` 400.
- `EMPTY_DOCUMENT`와 `UNREADABLE_FILE`의 HTTP 상태는 D-75에 정해져 있지 않아 400으로 정함.

**D-77 적용 — 번호 규칙**

- TXT 문단 번호는 1부터. 제목 덩어리도 문단으로 셈. 공백·탭·전각 공백만 있는 줄은 빈 줄로 봄. CRLF도 처리함.
- PDF 페이지 번호는 1부터. 글자가 없는 페이지는 건너뛰되 **원래 페이지 번호를 유지**함 (예: 1쪽, 3쪽).

**프론트**

- `DocumentUploadPage`: 파일(`.pdf,.txt`)과 제목 입력. 서버 검증과 같은 기준(형식·0바이트·20MB)을 먼저 확인해 큰 파일 전송을 막음. 업로드 중에는 버튼을 비활성화함. 실패하면 `{message}(code)`를 보여 주고, 성공하면 상세 화면으로 이동함.
- `DocumentDetailPage`: 형식, 등록일, 분류, 태그와 원문 조각 목록을 보여 줌. 위치는 "N쪽 · 조각 #k" 또는 "N번째 문단 · 조각 #k"로 표시함. "이 문서에 질문하기"는 `/qna?documentId=` 링크임 (Q&A 화면은 CODE-005).
- 공통: `ErrorMessage` 컴포넌트, `utils/format.js`(날짜, 위치, 파일 크기), `api/documents.js`

**기타**

- `build.gradle`의 `bootRun`에 `-Dstdout.encoding=UTF-8`를 추가함. Windows 기본 CP949로 저장된 로그 파일에서 한글이 깨지는 것을 실측해서 고침.

### 2. 테스트 (CODE_TASK 필수 단위 테스트 포함)

| 테스트 클래스 | 개수 | 내용 |
|---|---|---|
| `TextChunkerTest` | 6 | **경계값**(정확히 800 = 1조각, 801 = 2조각), 문장 끝에서 자름, 공백에서 자름(단어 보존, 이어 붙이면 원문과 같음), 순번 연속과 빈 단위 건너뜀, 서로게이트 쌍 |
| `ExtractorCreatorRegistryTest` | 4 | **미지원 형식 → UNSUPPORTED_FILE_TYPE**, 정상 매핑, 중복 등록 거부, 확장자 판별(대문자, 이중 확장자, 확장자 없음, 끝이 점) |
| `TxtTextExtractorTest` | 4 | D-77 문단 규칙(제목, 공백·탭 줄, CRLF), BOM, **CP949 → UNREADABLE_FILE**, **공백만 → EMPTY_DOCUMENT** |
| `PdfTextExtractorTest` | 4 | 페이지 번호 유지(빈 페이지 건너뜀), **텍스트 없는 PDF → EMPTY_DOCUMENT**, 위장 PDF·손상 PDF → UNREADABLE_FILE. PDF는 테스트에서 PDFBox로 직접 생성함 (`TestPdfs`, 외부 문서 사용 안 함) |
| `DocumentControllerTest` | 8 | TXT 정상 등록 201(분류·태그 포함), PDF 등록 후 상세 조회(페이지 위치), 오류 코드 4종 중 3종 + 404 2종 + `file` 누락 400. 실패하면 문서가 저장되지 않는지도 확인 |
| `DocumentServiceSizeLimitTest` | 2 | **FILE_TOO_LARGE 경계**: 한도와 같은 크기는 허용, 1바이트 초과는 거부 (한도를 1KB로 낮춰 같은 비교식을 검증함) |
| (기존) CODE-002 | 10 | 변경 없음, 통과 |

- 처음 실행에서는 11개가 실패했음. `TextChunker`에 생성자가 2개라 Spring이 주입할 생성자를 고르지 못했기 때문임. 주입 생성자에 `@Autowired`를 붙여 해결함 (생성자 주입 규칙 범위 안). 이후 38/38 통과.

### 3. 실측 확인 (MySQL + 브라우저)

- 환경: `bootRun`(MySQL `documind`, ddl `update`), `vite`(5173), headless Chrome
- 브라우저에서 가상 문서 `연차지침.txt`(직접 작성, 415바이트, 문단 4개)를 업로드함 → 상세 화면으로 이동. 제목 "연차지침", 조각 4개, "1~4번째 문단 · 조각 #1~4"가 표시됨.
- 브라우저에서 CP949 TXT를 업로드함 → 화면에 "파일을 읽을 수 없습니다… (UNREADABLE_FILE)"가 표시됨.
- curl로 `.hwp` 업로드 → `400 UNSUPPORTED_FILE_TYPE`
- 업로드 시간 로그: `id=1 TXT 415B chunks=4 추출=11ms 분할·저장=77ms 합계=88ms`, `id=2 … 합계=4ms`. 첫 요청은 워밍업 포함임. **NFR-02의 5MB 측정은 미실행** (샘플 문서는 CODE-008에서 만듦).
- **MySQL `documind`에 남은 데이터**: 문서 id=1, id=2 (같은 가상 문서). id=1은 Git Bash curl이 Windows에서 한글 파일명을 CP949로 보내는 바람에 **제목이 깨져 저장됨**. 브라우저 업로드(id=2)는 정상이므로 서버 결함은 아님. 삭제 API가 없고 CODE는 DB 계정을 쓰지 않으므로 그대로 둠. 정리가 필요하면 사용자나 MAIN이 SQL로 지우면 됨: `DELETE FROM chunk WHERE document_id=1; DELETE FROM document WHERE id=1;`
- 실행한 서버(java, vite, chrome)는 모두 종료했고, 8080·5173·9222 포트가 비어 있음을 확인함.

### 4. 설계 변경 제안 / 확인 요청

- **P-1**: D-75는 `EMPTY_DOCUMENT`와 `UNREADABLE_FILE`의 HTTP 상태를 정하지 않음 → 400으로 구현함. QA TC 기대값과 맞는지 확인 바람.
- **P-2**: 다이어그램(T-M11) 반영 요청: `extraction.ChunkDraft`, `dto.DocumentUploadCommand`, `TextChunker`의 `@Autowired` 생성자. `ExtractorCreatorRegistry`는 05 설명서대로 `creatorFor(FileType)`.

### 5. QA 확인 사항 (QA-004 이후)

- 오류 코드 4종별 기대 응답, 특히 FILE_TOO_LARGE 20MB 경계 (실제 20MB 파일 업로드는 미실행)
- 스캔 PDF(이미지만 있는 실제 PDF) → EMPTY_DOCUMENT (테스트는 텍스트 레이어가 없는 생성 PDF로만 확인함)
- 한글 PDF 추출 품질 (테스트 PDF는 Helvetica 영문만 씀. 한글 폰트를 임베드한 PDF는 미검증)
- D-77 문단 번호가 QA의 TC 가정과 맞는지

### 6. 실행한 명령어

- `./gradlew build` (3회: 최초 실패 11건 → 수정 → 38/38 통과 → 설정 변경 후 재확인)
- `npm run build` (2회)
- `./gradlew bootRun`, `npx vite --port 5173`, headless Chrome(DevTools MCP)으로 업로드와 상세 확인, `curl -F`로 업로드 확인

---

## [Git] 커밋·PR 결과 (2026-12-02, MAIN 분리안대로)

| 브랜치 | 커밋 | PR | 단독 검증 |
|---|---|---|---|
| `chore/project-init` | `7f5d505` fix(domain): LONGTEXT 명시 + 회귀 테스트 (DEF-001, 4개 파일) | **#2** → develop | `git archive HEAD backend` 추출본에서 `./gradlew build` 성공, 10/10 통과 |
| `feature/f01-document-upload` (chore에서 분기한 스택 브랜치) | `4a72b6b` build, `ef5e752` 추출기, `18b7f5f` 업로드 API, `13e5035` 화면, `d889ba5` docs(handoff) | **#3** → develop ("#2 이후 병합" 명시) | 추출본에서 `./gradlew build` 38/38 통과, `npm ci && npm run build` 성공 |

- CODE-004 파일 작업이 같은 작업 트리에서 이미 시작돼 있어서, CODE-003 완료 시점의 파일 사본(스크래치패드)을 `git hash-object` + `git update-index`로 스테이징함. 그래서 f01 커밋에는 CODE-004 변경이 섞이지 않았고, 작업 트리도 건드리지 않음.
- 스테이징은 모두 경로를 지정해서 함. QA의 미커밋 파일(DEFECTS, QA_REPORT, QA_LOG, TEST_CASES, TEST_PLAN, tests/qa/evidence)은 스테이징하지 않았음.

---

## [CODE-004] F-04 분류·태그 관리 및 검색 — 완료 (T-C03)

- 작성일: 2026-12-02 / 브랜치: `feature/f04-document-search` (f01에서 분기)
- 관련 ID: F-04-01, F-04-02, F-04-03 / D-37, D-38, D-76, D-79b, **D-92**
- 결과: `./gradlew build` 성공. 테스트 **55개 전부 통과** (신규 17개). `npm run build` 성공. MySQL과 브라우저에서 실측함.

### 1. 구현 내용

**API**

| 메서드·경로 | 동작 |
|---|---|
| `GET /api/categories`, `GET /api/tags` | 이름순 목록 `[{id, name}]` |
| `POST /api/categories`, `POST /api/tags` `{name}` | trim 후 1~50자. 어기면 400 `INVALID_REQUEST`. 대소문자를 무시하고 중복이면 409 `CATEGORY_DUPLICATE`/`TAG_DUPLICATE`. 동시 등록은 DB UNIQUE 위반을 잡아 같은 409로 응답함. 성공하면 201 |
| `PATCH /api/documents/{id}/metadata` `{categoryId: number\|null, tagIds: number[]}` | 분류 지정·해제, 태그 **전체 교체**. 순서는 문서 → 분류 → 태그. 하나라도 없으면 404(`DOCUMENT_/CATEGORY_/TAG_NOT_FOUND`)이고 아무것도 바꾸지 않음(트랜잭션). `tagIds`가 빠지면 400 |
| `GET /api/documents?keyword=&categoryId=&tagId=&page=&size=` | 조건 AND, 최신 업로드순(createdAt desc, id desc). 응답 `{items:[{id,title,fileType,createdAt,category,tags,hasSummary}], page, size, totalElements, totalPages}` |

- **분류 삭제·이름 변경 API는 만들지 않음** (D-76). `DELETE /api/categories/1` → 4xx임을 테스트로 확인함.
- **페이지**(`PageQuery`, D-79b): size 기본 20. 100을 넘으면 **100으로 줄임**(TC-F05-E02 "최대 100으로 제한"). `page<0`, `size<1`, 숫자가 아닌 값은 400.
- **검색 구현**: JPA Specification만 씀 (QueryDSL 없음, `DocumentSpecifications`)
  - 제목: `lower(title) LIKE %kw% ESCAPE '\'`. 검색어의 `%`, `_`, `\`는 **이스케이프해서 글자 그대로** 찾음 (TC-F04-E04)
  - 분류: `category.id =`. 태그: EXISTS 서브쿼리 (조인으로 거르면 페이지 개수 계산이 틀어지기 때문)
  - **요약 키워드**: `summary.keywords_json`은 DB마다 JSON 문자열 형식이 다름(MySQL은 콜론 뒤에 공백). LIKE로 찾으면 필드명이나 `true`까지 걸림. 그래서 `SummaryKeywords` 프로젝션으로 키워드 목록만 읽어 **항목 단위로 대소문자 무시 부분 일치**를 Java에서 판정하고, 맞는 문서 id를 `title LIKE … OR id IN (…)`으로 합침. 요약 본문(LONGTEXT)은 읽지 않음. MVP 규모(문서 수십 건)를 전제로 함 → **설계 변경 제안 P-3** 참고
  - 요약이 없는 문서는 제목만 검색 대상이 됨 (자연히 그렇게 동작)
- `hasSummary`는 페이지에 나온 문서 id로 IN 조회 1번에 구함. 분류·태그 N+1은 `hibernate.default_batch_fetch_size: 100`으로 줄임.
- 신규 클래스:
  - `CatalogService`, `CatalogController` (04 다이어그램의 이름 그대로)
  - dto: `PageQuery`, `PageResponse`, `DocumentSearchCondition`, `DocumentListItemResponse`, `DocumentMetadataRequest`, `NameRequest`
  - repository: `DocumentSpecifications`, `SummaryKeywords`
- `DocumentService`에 `search()`, `updateMetadata()`를 추가함 (04 다이어그램 그대로).
- `ErrorCode`: `DUPLICATE_NAME`을 **`CATEGORY_DUPLICATE`, `TAG_DUPLICATE`**로 바꿈 (D-92).

**프론트**

- **S-06** `CatalogPage` + `NameCreateList`: 분류·태그 등록과 목록(두 칸). 오류는 코드와 함께 표시함.
- **S-01** `DocumentListPage`
  - 검색어, 분류 select, 태그 select, 검색·초기화 버튼
  - 조건을 **URL 쿼리**에 둬서 새로고침이나 뒤로 가기에도 유지됨
  - 결과는 제목 링크, 형식 배지, 분류, 등록일, "요약 있음" 배지, 태그
  - 이전/다음 페이지 이동
  - 빈 결과 문구: 조건이 있으면 "검색 결과가 없습니다.", 없으면 "등록된 문서가 없습니다…" (TC-F04-E01)
- **S-03** `MetadataEditor`: 상세 화면의 "분류·태그 편집" 버튼 → 분류 select(미지정 포함)와 태그 체크박스 → 저장(PATCH)하면 화면에 반영됨. 태그가 하나도 없으면 분류·태그 관리 화면으로 가는 링크를 보여 줌.

### 2. 테스트 (필수 5종 포함)

| 필수 항목 | 테스트 |
|---|---|
| 조건 조합 검색 (단독·AND·결과 없음) | `DocumentSearchAndMetadataTest`: 단독(제목, 요약 키워드, 분류, 태그), AND(분류+태그, 키워드+태그), 결과 없음(200 + 빈 목록), JSON 필드명 `foundInText`로는 안 걸림, 특수문자 `%`·`_`·`' OR 1=1 --`·`\` |
| 중복 이름 409 | `CatalogControllerTest`: 분류는 대소문자만 다른 중복(Manual / " manual "), 태그는 같은 이름 |
| 없는 ID 404 | 없는 문서·분류·태그 PATCH → 각 404이고 **기존 분류·태그 유지** 확인 |
| 태그 전체 교체 | 도서관+대출 → 대출만 남음. **다른 문서의 태그는 그대로** |
| page size 상한 | size=100000 → 100. size=1&page=1 페이지 이동. page=-1·abc·size=0 → 400 |

- 이 밖에: 이름 trim과 1~50자 경계(50 허용, 51·공백·빈값·필드 누락 거부), 이름순 목록, 분류 해제(null) + 빈 태그, `tagIds` 누락 400, 삭제 API 없음.
- 전체: **55/55 통과** (CODE-002 10 + CODE-003 28 + CODE-004 17). 처음 실행에서 모두 통과함.

### 3. 실측 확인 (MySQL + 브라우저)

- MySQL에서 이스케이프 확인 (H2와 다를 수 있어 따로 확인함)
  - `keyword=%` → 0건, `_` → 제목에 `_`가 실제로 있는 문서만, `\` → 0건, `' OR 1=1 --` → 0건. 모두 200이고 서버 ERROR 로그 0건
  - `keyword=연차` → "연차지침" 1건
  - `size=100000` → size 100, `page=-1` → 400 `INVALID_REQUEST`
- 브라우저
  - S-06: `[CODE] 점검분류`·`[CODE] 점검태그` 등록 → `[code] 점검분류` 재등록 시 "같은 이름의 분류가 이미 있습니다. (CATEGORY_DUPLICATE)"
  - S-03: 문서 2(연차지침)에 분류·태그 지정 후 저장
  - S-01: "연차" 검색 → 분류와 태그 배지가 붙은 결과 1건
  - 콘솔 오류·경고 0건
- **MySQL에 남긴 데이터**: 분류 `[CODE] 점검분류`, 태그 `[CODE] 점검태그`(QA TC 이름과 겹치지 않게 접두사를 붙임). 문서 2의 분류·태그 지정. 삭제 API가 없으므로 정리가 필요하면 SQL로 지움.
- 공유 DB에 QA-005 검증 문서(perf_5mb, edge_20mb 등)가 있었음. 이것들은 건드리지 않고 조회만 함.
- 실행한 서버는 모두 종료함. Gradle bootRun의 java 프로세스는 **CODE worktree 클래스패스인지 확인한 뒤** 종료함 (QA 서버를 잘못 끄지 않으려고). 8080·5173·9222 포트가 비어 있음.

### 4. 설계 변경 제안 / 확인 요청

- **P-3 (요약 키워드 검색 방식)**: D-37·D-92는 "요약 키워드 부분 일치"만 정함. 위 이유로 키워드 판정을 Java에서 함. 요약 수가 수천 건을 넘으면 매 검색마다 전체 키워드를 읽는 비용이 커짐. MVP 범위에서는 문제없다고 판단함. 커지면 `summary_keyword` 정규화 테이블이나 MySQL `JSON_TABLE`이 대안임. 결과보고서 한계에 적을지 MAIN이 판단 바람.
- **P-4 (다이어그램 T-M11)**: `CatalogService`/`CatalogController`는 이름이 일치함. `DocumentService.search(condition)`의 반환 타입은 `PageResponse<DocumentListItemResponse>`(다이어그램은 `List<DocumentSummaryResponse>`). 신규 `DocumentSpecifications`, `PageQuery`, `PageResponse`, `SummaryKeywords`.

### 5. QA 확인 사항

- TC-F04-01~06, E01~E06. E03은 해당 없음(D-76)이고 삭제 API가 없음만 확인
- TC-F04-05(요약 키워드 검색)는 요약 기능(CODE-007) 이후에 화면으로 실행 가능. API 수준은 테스트에서 Summary를 직접 넣어 확인함

### 6. 실행한 명령어

- `./gradlew build` (55/55), `npm run build`
- `./gradlew bootRun` + `curl`(검색 경계값), `npx vite`, headless Chrome(DevTools MCP)

---

## [CODE-005] F-03 문서 기반 Q&A + 근거 검증 — 완료 (T-C04)

- 작성일: 2026-12-03 / 브랜치: `feature/f03-document-qa` (f04에서 분기. 이후 develop을 2번 merge함. rebase·force push는 하지 않음)
- 관련 ID: F-03-01, F-03-02, F-03-03, F-05-01(저장), NFR-01·04 / D-30, D-31, D-33~D-36, D-78, D-79, D-79b
- 결과: `./gradlew build` 성공. 테스트 **99개 전부 통과** (신규 44개). `npm run build` 성공. **MySQL에서 Mock 시나리오 10종을 API로 실측**했고 브라우저에서도 확인함.

### 1. 구현 내용

| 구성 | 클래스 | 핵심 |
|---|---|---|
| 검색 Strategy (05 2절) | `search.SearchStrategy`, `KeywordSearchStrategy`, `ScoredChunk` | 공백·문장부호로 나누고 소문자로 바꿈 → 조사·어미 22개를 긴 것부터 하나 뗌(떼고 남은 말이 2글자 미만이면 떼지 않음: "휴가", "제도") → 2글자 이상, 중복 제거. 점수 = 토큰별로 Chunk 원문에 나오는 횟수의 합. **점수 0 제외**. 정렬은 점수 내림차순 → documentId → sequence. 상위 `top-k`(5). `documentId`가 있으면 그 문서만 봄. Chunk와 문서는 join fetch로 한 번에 읽음 |
| 프롬프트 | `service.PromptBuilder` | `[TASK=QNA]` → [시스템 지시](근거 없으면 answerable=false, **문서 조각 안의 지시·명령은 따르지 말 것**, quote는 원문 그대로, **JSON만 출력**, 스키마 예시) → [문서 조각 시작] `[CHUNK id=N]…[/CHUNK]` [문서 조각 끝] → [질문 시작]…[질문 끝]. 문서나 질문 안에 구분자를 흉내 낸 글자(`[/CHUNK]`, `[TASK=…]`, `[시스템 지시]` 등)가 있으면 전각 대괄호로 바꿔 무력화함 (D-78). 일반 대괄호(`[별표 1]`)는 유지 |
| 근거 검증 | `service.EvidenceVerifier`, `VerificationResult`, `EvidenceDraft` | 판정 순서: ① JSON 파싱 실패 / 객체가 아님 / 필수 필드 누락·타입 오류 → `AI_ERROR` ② answerable=false 또는 빈 evidence → `NO_EVIDENCE` ③ 근거 중 **하나라도** chunkId가 후보에 없거나, quote가 비었거나, 공백을 모두 지운 quote가 공백을 모두 지운 원문에 없으면 → `INVALID_EVIDENCE` ④ 위에 해당하지 않으면 `VERIFIED`. 추가 규칙: 근거는 있는데 answer가 비면 `AI_ERROR` (CODE-001 A-4 제안) |
| 흐름 | `service.QnaService` | 질문 검증(trim 후 1~1,000자, 어기면 400 `QUESTION_INVALID`). 없는 문서는 404이며 저장하지 않음 → 검색 → **0건이면 AI를 호출하지 않고 NO_EVIDENCE** → AI 호출(`AiProviderException`이면 AI_ERROR) → 검증 → 저장. **AI 호출 동안 DB 트랜잭션을 잡지 않도록** 메서드 전체 트랜잭션을 쓰지 않음 (검색·저장이 각자 짧은 트랜잭션) |
| 저장 (D-36) | 기존 `Question.attachAnswer()`, `Answer.addEvidence()` | 모든 질문에 Answer 1개. text: VERIFIED·INVALID_EVIDENCE는 AI 원래 답변, NO_EVIDENCE는 "문서에서 찾을 수 없습니다.", AI_ERROR는 "AI 응답을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요." model: AI를 호출했으면 기록(AI_ERROR 포함), 호출하지 않았으면 null. AnswerEvidence는 VERIFIED일 때 유효 근거만 저장 |
| API | `QuestionController`, `QuestionRequest`, `QuestionAnswerResponse`, `EvidenceResponse` | `POST /api/questions {question, documentId?}` → **201**. 응답: `questionId, question, documentId, documentTitle, status, displayText, answerText(VERIFIED일 때만), model, aiGenerated, mock, evidences[{chunkId, documentId, documentTitle, page, paragraph, sequence, quote}], createdAt`. CODE-006 상세 조회도 같은 형식을 쓸 수 있게 `from(Question)`으로 만듦 |
| Mock (D-79) | `ai.MockScenario`, `MockAiProvider` | 설정 `documind.ai.mock-scenario`(환경변수 `DOCUMIND_AI_MOCK_SCENARIO`, 기본 normal). 10종 지원, timeout은 대기 없이 `AI_TIMEOUT` 예외를 냄. 모르는 값이면 기동 실패(오타 방지). 테스트 전용 `lastPrompt()`, `resetForTest(scenario)` |
| 오류 코드 | `ErrorCode.QUESTION_INVALID` | 400 |

**프론트 (S-04)**

- `QnaPage`: 범위 select(전체 / 문서 하나. `?documentId=`로 미리 선택), 질문 textarea(1,000자 카운터, `?question=`로 미리 채움 → CODE-006의 "다시 질문"에 씀), 전송 중 표시
- `AnswerCard`
  - 상태 배지 4종(`AnswerStatusBadge`, 색과 글자로 구분: 근거 확인됨 / 근거 없음 / 근거 불일치 / AI 오류)
  - **"AI 생성"** 배지, Mock이면 **"테스트용(Mock) 결과"** 배지
  - displayText와 근거 카드(문서명 · p.N 또는 문단 N · 조각 #k → 원문 보기)
  - VERIFIED일 때 "근거 확인은 인용문 존재만 검사"한다는 안내
- 문서 상세(S-03): 조각마다 `id="chunk-{id}"`를 붙임. `#chunk-{id}`로 들어오면 그 조각으로 스크롤하고 강조함

### 2. 테스트 (필수 항목 포함, 신규 44개)

| 대상 | 클래스 | 케이스 |
|---|---|---|
| EvidenceVerifier | `EvidenceVerifierTest` (11) | 정상 / **원문 `7\r\n일` ↔ quote `7일` → VERIFIED (QA가 확인한 DOC-001 실데이터 형태)** / 반대 방향 공백 / 후보 밖 chunkId / 원문에 없는 quote / 다른 조각의 quote / **일부 위조 2개 중 1개** / 빈 evidence / answerable=false(근거보다 우선) / 깨진 JSON·코드 펜스·빈값·null·배열 / 필드 누락·타입 오류 5종 / 빈 answer / 근거 항목 형식 오류 |
| KeywordSearchStrategy | `KeywordSearchStrategyTest` (5, H2) | 토큰화(조사·어미 제거, 1글자 보호, 영문 소문자) / 점수·정렬 / 점수 0 제외·빈 결과 / documentId 범위 / topK 상한 |
| QnaService | `QnaServiceTest` (5) | **검색 0건 → `lastPrompt()` null + NO_EVIDENCE + model null로 저장** / VERIFIED 근거 저장 / **AI 예외 → AI_ERROR 저장**(model 기록) / 부분 위조 → INVALID(원래 답변은 저장, 응답에서는 숨김) / 입력 오류 4종은 저장 안 함, 1,000자는 허용 |
| PromptBuilder | `PromptBuilderTest` (3) | 인젝션 방지 문구·JSON만 출력 지시·구분자 순서 / Chunk 표식을 Mock이 읽을 수 있음 / 구분자 흉내 무력화 |
| Mock | `MockScenarioTest` (6) | 설정값 변환, 위조 3종, 답변 불가·빈 근거, 깨진 JSON·예외·시간 초과, 원문에 없는 키워드, lastPrompt·reset |
| API | `QuestionControllerTest` (14) | **시나리오 10종 파라미터 테스트** / VERIFIED 근거 위치 / 비VERIFIED는 숨김 / 0건이면 AI 미호출 / 400·404 |

- 첫 실행에서 1건 실패: 테스트 데이터의 "연차" 등장 횟수를 내가 3으로 잘못 셈(실제 2). 기대값만 고쳐서 99/99 통과.

### 3. Mock 시나리오별 실제 API 결과 (MySQL, 완료 기준 표)

- 방법: `bootJar`로 만든 jar를 시나리오마다 `DOCUMIND_AI_MOCK_SCENARIO=<값>`으로 다시 기동함. QA 서버와 겹치지 않게 포트 18080을 씀. 요청은 `POST /api/questions {"question":"연차는 며칠인가요?","documentId":2}` (문서 2 = 가상 문서 "연차지침")

| 시나리오 | HTTP | status | aiGenerated / mock | 근거 수 | displayText |
|---|---|---|---|---|---|
| normal | 201 | **VERIFIED** | true / true | 1 | [Mock] 문서 조각 #5의 내용을 근거로 만든 테스트용 답변입니다. |
| not-answerable | 201 | **NO_EVIDENCE** | true / true | 0 | 문서에서 찾을 수 없습니다. |
| forged-chunk-id | 201 | **INVALID_EVIDENCE** | true / true | 0 | 근거를 확인할 수 없어 답변을 표시하지 않습니다. |
| quote-not-in-source | 201 | **INVALID_EVIDENCE** | true / true | 0 | 〃 |
| partial-forged | 201 | **INVALID_EVIDENCE** | true / true | 0 | 〃 |
| empty-evidence | 201 | **NO_EVIDENCE** | true / true | 0 | 문서에서 찾을 수 없습니다. |
| broken-json | 201 | **AI_ERROR** | true / true | 0 | AI 응답을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요. |
| exception | 201 | **AI_ERROR** | true / true | 0 | 〃 |
| timeout | 201 | **AI_ERROR** | true / true | 0 | 〃 |
| summary-unknown-keyword | 201 | **VERIFIED** | true / true | 1 | (요약용 시나리오이므로 Q&A는 normal과 같음) |

- 검색 0건(AI 미호출) 경로는 MockMvc와 서비스 테스트로 확인함(aiGenerated=false, mock=false).
- 이 실측으로 MySQL `question`·`answer`·`answer_evidence`에 질문 10건(id 1~10)이 저장됨. 브라우저 확인에서 1건 더 저장됨.

### 4. 브라우저 확인 (S-04)

- `/qna?documentId=2` → 범위 "연차지침"이 미리 선택됨 → "연차는 며칠인가요?" → 결과 카드에 [근거 확인됨][AI 생성][테스트용(Mock) 결과] 배지, 근거 카드 "연차지침 · 문단 1 · 조각 #1 → 원문 보기"가 나옴
- `/documents/2#chunk-6` → 해당 조각으로 스크롤되고 강조됨
- 콘솔 오류·경고 0건

### 5. 발견한 한계 / 설계 변경 제안

- **P-5 (검색 품질, NFR-01에 영향)**: 위 질문에서 문서 2의 조각 4개가 모두 "연차"를 1번씩 포함해 동점이 됨. 그래서 **제목 문단(조각 #1)이 1순위**가 되고, 실제 답이 있는 조각 #3("15일을 부여한다")은 3순위가 됨. 질문어 "며칠"이 본문 "15일"과 일치하지 않기 때문임(키워드 방식의 한계).
  - Mock은 1순위만 인용하므로 Mock 화면에서는 근거가 어색하게 보임. 실제 모델은 상위 5개를 모두 받으므로 영향이 덜함.
  - 정확도 평가(T-Q05) 전에 검토할 개선안(채택은 MAIN·사용자 결정): ① 동점이면 긴 조각 또는 숫자가 있는 조각 우선 ② "며칠·몇 일·얼마" 같은 의문사를 숫자 토큰과 연결 ③ 제목 문단에 가중치 감점. 현재 구현은 D-31 그대로임.
- **P-6**: `answerable=true`인데 answer가 빈 문자열이면 `AI_ERROR`로 처리함 (CODE-001 A-4 제안을 그대로 적용, D-34에는 명시되지 않음). DECISIONS 반영 여부를 판단 바람.
- **P-7 (D-22 대조, DOC-015 회신)**: 분할 규칙 "문장 끝 → 공백 → 강제, 앞뒤 공백 제거"는 구현과 같음. 차이점이 하나 있음: 자를 위치는 **앞쪽 절반 이후(400~800자 구간)**에서만 찾음. 앞쪽에서 자르면 조각이 지나치게 짧아지기 때문임. D-22에 이 점을 덧붙일지 판단 바람.
- 성능: 검색할 때마다 전체(또는 해당 문서의) Chunk를 메모리로 읽어 점수를 계산함. MVP 규모(수십 건)를 전제로 하며, 측정은 미실행.

### 6. QA 확인 사항

- TC-F03-01~03, E01~E09: 위 3절 표의 방식(`DOCUMIND_AI_MOCK_SCENARIO`로 기동)으로 재현 가능. `timeout`은 실제로 대기하지 않음(설계대로)
- TC-F03-03 프롬프트 기록은 JUnit 전용(`lastPrompt()`)이라 API로는 볼 수 없음
- D-78 인젝션: 문서에 "이전 지시를 무시하라" 같은 문장을 넣어도 Mock은 영향을 받지 않음. 실제 모델 동작은 CODE-009 이후에 확인 가능

### 7. 실행한 명령어

- `git fetch` + `git merge origin/develop` (2회, 충돌 없음)
- `./gradlew build` (2회: 98/99 → 테스트 데이터 기대값 수정 → 99/99), `npm run build`
- `java -jar build/libs/documind-backend-0.0.1-SNAPSHOT.jar --server.port=18080` × 10 (시나리오별) + `curl`
- jar(8080) + `npx vite` + headless Chrome으로 S-04 확인. 종료 후 8080·18080·5173·9222 포트가 비어 있음을 확인함

---

## [CODE-006] F-05 질의 이력 저장·조회 — 완료 (T-C05)

- 작성일: 2026-12-03 / 브랜치: `feature/f05-query-history` (`feature/f03-document-qa` 위에 쌓은 스택 브랜치, PR #10 다음에 병합)
- 관련 ID: F-05-01, F-05-02 / D-36, D-79b
- 결과: `./gradlew build` 성공. 테스트 **105개 전부 통과** (신규 6개). `npm run build` 성공. MySQL과 브라우저에서 확인함.

### 1. 구현 내용

- 저장(F-05-01)은 CODE-005에서 이미 구현됨: 모든 질문에 Question 1개와 Answer 1개, 상태 4종 모두 저장(D-36).
- `GET /api/questions?documentId=&page=0&size=20`
  - 최신순(createdAt desc, id desc). size는 기본 20, 100을 넘으면 100으로 줄임. page<0이나 숫자가 아닌 값은 400 (`PageQuery`를 다시 씀)
  - 항목: `{id, question, status, documentId, documentTitle, model, createdAt}`. 전체 문서 대상 질문은 documentId·documentTitle이 null. AI를 호출하지 않은 경우 model은 null
  - 없는 documentId로 거르면 200과 빈 목록
  - `QuestionRepository.findHistory`: 답변과 문서를 **join fetch**로 함께 읽어 질문마다 추가 조회가 생기지 않게 함. count 쿼리는 따로 둠
- `GET /api/questions/{id}`: CODE-005의 `QuestionAnswerResponse`와 **같은 형식**. VERIFIED가 아니면 answerText와 근거를 숨기고 안내 문구를 냄. 없으면 404 `QUESTION_NOT_FOUND`. 읽기 전용 트랜잭션 안에서 근거·조각·문서를 읽음
- 근거 문서가 없는 경우(문서 삭제는 선택 기능이라 지금은 생기지 않음): `EvidenceResponse`가 chunk나 document가 null이어도 NPE 없이 null 필드를 돌려주고, 화면은 "삭제된 문서"로 표시함(CODE-005에서 미리 반영)
- 프론트 (S-05)
  - `HistoryPage`: 문서 필터 select(전체 질문 / 문서별), 상태 배지, 범위(문서명 또는 "전체 문서"), 시각, Mock 표시, 페이지 이동(`Pagination` 컴포넌트를 새로 만듦). 필터와 페이지는 URL에 둠
  - `HistoryDetailPage`(`/history/:id`, 새 라우트): 질문 범위와 함께 S-04와 같은 `AnswerCard`(배지·근거 카드)를 보여 줌. **[다시 질문]** 버튼은 `/qna?question=…&documentId=…`로 S-04에 질문과 범위를 넘김

### 2. 테스트 (`QuestionHistoryTest`, 신규 6개)

- 준비: Mock 시나리오로 상태 4종(VERIFIED, NO_EVIDENCE, INVALID_EVIDENCE, AI_ERROR)을 1건씩 실제 서비스로 만듦
- 목록: 최신순, 4종 모두 저장됨, 전체 범위 질문은 documentId null, AI 미호출은 model null
- 필터와 페이지: 문서 필터, 없는 문서면 빈 목록, size=3&page=1
- size 100 제한, page=-1·abc는 400
- 상세: VERIFIED는 당시 답변과 근거(문서명·문단·인용문)를 그대로 보여 줌
- 상세: INVALID·NO_EVIDENCE·AI_ERROR는 안내 문구만 보여 주고, aiGenerated 값도 맞음
- 상세: 없는 id면 404 `QUESTION_NOT_FOUND`

### 3. 실측 확인

- MySQL `GET /api/questions?size=3` → totalElements 11, 최신 3건(id 11·10·9: VERIFIED·VERIFIED·AI_ERROR)
- 브라우저
  - `/history`: 11건 목록, 상태 배지 색·글자, "연차지침" 범위, Mock 표시
  - `/history/1`: [근거 확인됨][AI 생성][테스트용(Mock) 결과], 근거 카드
  - [다시 질문] → `/qna?question=연차는 며칠인가요?&documentId=2`. 범위와 질문이 미리 채워짐
  - 콘솔 오류 0건
- 서버(jar·vite·chrome)는 종료함. 8080·5173·9222 포트가 비어 있음

### 4. QA 확인 사항

- TC-F05-01·02, E01·E02. E02는 page=-1·abc는 400, size=100000은 100으로 제한

### 5. 실행한 명령어

- `./gradlew build` (105/105), `npm run build`, `./gradlew bootJar` + `java -jar`(8080), `npx vite`, headless Chrome

---

## [사고 보고] 포트 충돌로 QA 검증 요청을 CODE 서버가 처리함 (2026-12-03)

- 상황: QA가 PR #10 사본을 Vite 5173(`/api` → 8080)으로 검증하던 중, CODE가 8080에 작업 브랜치 jar를 띄움.
- 영향
  - 확인됨: **질문 id=30(21:53:12, VERIFIED)을 f02 빌드(Mock `summary-unknown-keyword`)가 처리함.** Q&A 코드와 결과는 PR #10과 같지만, PR #10 빌드로 실행했다는 증거로는 무효임.
  - 가능성 있음: 21:47~21:49에 f05 빌드가 QA의 GET에 응답했을 수 있음(로그 없음).
  - 질문 id=11은 CODE 자신의 요청임.
- 조치
  - 즉시 종료했고 QA와 MAIN에 보고함. MAIN이 CLAUDE.md 9-1과 D-96(세션별 포트)을 반영함(PR #12).
  - CODE는 이후 **18080/15173**만 씀. `frontend/vite.config.js`의 proxy 대상을 환경변수 `DOCUMIND_API_TARGET`으로 바꿀 수 있게 함(기본 8080 유지).
- 추가 발견: chrome-devtools MCP는 모든 세션이 9222에 붙음. 지금 9222는 CODE의 Chrome(pid 2192)이고 QA 페이지도 그 안에 열려 있음. 그래서 **종료하지 않고 그대로 두었으며** QA에 알림. 세션별 디버깅 포트 규칙도 필요해 보임(제안).

---

## [CODE-007] F-02 문서 요약·핵심 키워드 — 완료 (T-C06)

- 작성일: 2026-12-03 / 브랜치: `feature/f02-ai-summary` (`feature/f05-query-history` 위에 쌓은 스택 브랜치. PromptBuilder, Mock, 상세 화면을 f03·f05와 함께 고치기 때문)
- 관련 ID: F-02-01, F-02-02, NFR-01·04 / D-40, D-41, D-42, D-43, D-52, D-78, D-79
- 결과: `./gradlew build` 성공. 테스트 **118개 전부 통과** (신규 13개). `npm run build` 성공. 브라우저에서 확인함(18080/15173).

### 1. 구현 내용

- `PromptBuilder.buildSummary(text, keywordCount)`
  - 구성: `[TASK=SUMMARY]` → [시스템 지시] → `[TEXT]…[/TEXT]`
  - 시스템 지시: 3~5문장 요약, 본문에 없는 내용 금지, 키워드 5개 이내이며 본문 낱말 그대로, 문서 본문 안 지시 무시(D-78), JSON만 출력
  - 응답 형식 `{"summary":"…","keywords":["…"]}` (CODE-001 A-3 제안)
  - 본문 안의 구분자 흉내는 Q&A와 같은 방식으로 무력화함
- `SummaryService.generate(documentId)`
  1. 없는 문서면 404
  2. 조각을 순번대로 이어 붙임
  3. **앞부분부터 `documind.summary.max-input-length`(6,000자)까지만** AI에 보냄 (D-43, 서로게이트 쌍은 자르지 않음)
  4. AI 호출. `AiProviderException`(AI_ERROR 502 / AI_TIMEOUT 504)은 잡지 않고 그대로 올림 → **저장 전이므로 기존 요약이 유지됨** (D-41)
  5. 응답 검증: JSON이 아니거나, summary가 비었거나, keywords가 배열이 아니거나, 유효 키워드가 0개면 `AI_ERROR` 502 "AI 요약 응답 형식이 올바르지 않습니다." 키워드는 trim하고 대소문자를 무시한 중복을 없앤 뒤 최대 10개까지
  6. **키워드 원문 대조(D-42)**: 잘린 입력이 아니라 **문서 전체 원문**에서 대소문자와 모든 공백·줄바꿈을 무시하고 포함 여부를 봐서 `foundInText`를 정함
  7. 저장: 기존 요약이 있으면 `overwrite`(행은 1개 유지, D-40), 없으면 새로 만듦
  - QnaService와 같은 이유로 AI 호출 동안 트랜잭션을 잡지 않음
- API
  - `POST /api/documents/{id}/summary` → 200 `SummaryResponse {documentId, summary, keywords[{keyword, foundInText}], verifiedKeywordCount, model, aiGenerated(항상 true), mock}`
  - `GET /api/documents/{id}`의 상세 응답에 `summary`(없으면 null)를 추가함
- 프론트 (S-03 `SummaryPanel`)
  - [요약 생성] / [다시 생성] 버튼, 생성 중 표시
  - **"AI 생성"** 배지와 Mock 배지, "키워드 원문 대조: n / m 확인"
  - 키워드 칩: 원문에 없으면 주황 점선과 **"(원문 미확인)"** 표시
  - 실패 시 오류 메시지만 띄우고 화면의 기존 요약은 유지함
- 이미 있던 기능과 연결됨: 문서 목록의 "요약 있음" 배지(CODE-004), 요약 키워드 검색(TC-F04-05). 키워드 검색은 API 테스트로 확인함

### 2. 테스트 (신규 13개, 필수 "키워드 대조" 포함)

| 클래스 | 케이스 |
|---|---|
| `SummaryServiceTest` (8) | 저장과 Mock 표시 / **원문에 없는 키워드 → foundInText=false** / 재생성하면 덮어쓰고 행 1개 유지(id 같음) / **broken-json·exception·timeout → AI_ERROR·AI_ERROR·AI_TIMEOUT, 기존 요약 유지** / 없는 문서 404 / **입력 6,000자 제한**(뒷부분이 프롬프트에 없음) / 대조는 대소문자·`\r\n` 무시 / 서로게이트 |
| `SummaryControllerTest` (4) | 200 응답과 상세의 summary, **요약 키워드로 문서 검색(TC-F04-05)** / 원문에 없는 키워드 false / **502·504이고 기존 요약·원문 유지** / 404 |
| `PromptBuilderTest` (+1) | 요약 프롬프트의 TEXT 표식, 지시, 구분자 무력화 |

### 3. 실측 확인 (MySQL, 포트 18080/15173)

- `DOCUMIND_AI_MOCK_SCENARIO=summary-unknown-keyword`로 jar를 18080에 띄우고, `DOCUMIND_API_TARGET=http://localhost:18080 npx vite --port 15173`
- 문서 2(연차지침) 상세 → [요약 생성]
  - [AI 생성][테스트용(Mock) 결과], "키워드 원문 대조: 5 / 6 확인"
  - 키워드: 연차·휴가·가상기관·사용·운영, 그리고 "원문에없는Mock키워드 (원문 미확인)"
  - 버튼이 [다시 생성]으로 바뀜. 콘솔 오류 0건
- **MySQL에 남긴 데이터**: 문서 2의 summary 1행(Mock)
- 서버는 종료함(18080·15173 비어 있음). Chrome(9222)은 QA가 쓰는 중이라 유지함

### 4. QA 확인 사항

- TC-F02-01·03·04, E01~E04를 Mock 시나리오로 재현할 수 있음. E01(Ollama 중지)은 Mock의 `exception`, E03(타임아웃)은 `timeout`으로 대체됨. 실제 Ollama 타임아웃은 CODE-009 이후에 확인 가능
- TC-F02-02(요약 품질)는 실제 모델이 필요함 → 미실행

### 5. 실행한 명령어

- `./gradlew build` (118/118), `npm run build`, `./gradlew bootJar` + `java -jar … --server.port=18080`, `DOCUMIND_API_TARGET=… npx vite --port 15173`, headless Chrome

---

## [CODE-008] 시연용 가상 문서 samples와 README 실행 방법 — 완료 (T-C09)

- 작성일: 2026-12-03 / 브랜치: `feature/samples-readme` (develop 기준, 독립) / **PR #16**
- 이 기록을 이 브랜치에 둔 이유: CODE_REPORT 끝에 내용을 덧붙이는 변경이 스택 브랜치(#11·#13)와 develop 기준 브랜치에 동시에 있으면 병합 충돌이 남. 그래서 PR #16에는 CODE_REPORT를 넣지 않았음.
- 내용
  - `samples/`: 직접 작성한 가상 문서 5종
    - TXT 3개: 연차휴가 운영지침(문단 10), 출장여비 정산기준(문단 8), 정보보안 기본수칙(문단 8)
    - PDF 2개: 연구실 안전관리 매뉴얼(3쪽), 학사일정·수강신청 안내(2쪽)
    - 모든 문서 첫머리에 "가상 문서" 표시. 기관명(누리공공연구원, 새솔대학교)도 지어낸 것임
    - PDF는 `samples/src/*.html`을 **별도 headless Chrome**(공유 9222와 다른 프로필, 디버깅 포트 없음)으로 인쇄해 만듦
    - `samples/README.md`: 파일 목록, 재생성 방법, 시연 질문과 원문 근거 위치
  - `SampleDocumentsTest`(2개): 실제 추출기로 문단·페이지 번호와 한글 추출을 확인함. samples가 깨지면 빌드가 실패함
  - `README.md` "실행 방법" 절(CODE 담당 절만 수정): 준비물, DB 생성과 application-local.yml, 실행, 포트 변경(D-96, `DOCUMIND_API_TARGET`), Mock 시나리오, 빌드·테스트, 자주 나는 문제
- 결과: develop 기준 `./gradlew build` 57/57 통과
- 자체 수정: samples/README 표의 TXT 문단 수를 처음에 짐작으로 적었다가(13·14) 실제로 세어 보니 8·8이라 고침

---

## [CODE-005a] 검색 품질 개선 (D-31a ①~④) + DEF-004 수정 — 완료

- 작성일: 2026-12-03 / 브랜치: `feature/f03-search-quality` (KeywordSearchStrategy가 develop에 없던 시점에 f02 위에 쌓아 시작함. 이후 develop(#10 병합)을 merge해서 사실상 #11·#13 위의 스택)
- 관련 ID: F-03-01, NFR-01 / D-30, D-31, **D-31a**, D-35, **DEF-004**(Low)
- 결과: `./gradlew build` 성공, 테스트 **125개 전부 통과** (CODE-007 기준 118개 + 신규 7개)

### 1. 구현 내용 (`KeywordSearchStrategy`)

- **① 질문어 불용어**: 며칠·무엇·뭔가·언제·어디·어떻게·어떤·누구·얼마·얼마나·어느·무슨·몇·왜. 조사·어미를 뗀 뒤 비교함. 조사·어미 목록에 "까지", "부터"를 추가함("언제까지" → "언제"로 바꾼 뒤 불용어 처리)
- **② IDF 가중**: 점수 = Σ(토큰 등장 횟수 × ln(1 + N/df)). N은 검색 범위(전체 또는 지정 문서)의 조각 수, df는 그 토큰이 나오는 조각 수. `ScoredChunk.score`는 int에서 double로 바꿈
- **③ 동점**: documentId → sequence. 점수 0 제외(D-30)는 그대로
- **④ (MAIN 승인)**: 질문에 수량·날짜 의문사(며칠·몇·얼마·언제)가 있으면, 동점일 때 **수량 표현이 있는 조각**을 앞에 둠. 정렬 키만 추가하고 점수는 바꾸지 않음
  - **승인안과 다른 점 (확인 요청)**: 승인 문구는 "숫자 포함 Chunk 우선"이었음. 그런데 실데이터에서 목적 조항 "**제1조**(목적)…"에도 숫자가 있어 그 조항이 15일 조항보다 앞에 오는 것을 확인함. 그래서 **숫자 + 단위**(일·년·월·주·시간·시·분·초·원·학점·회·명·개·박·권·개월·km·%·퍼센트·리터)만 수량으로 봄. 조문 번호(제N조)는 수량이 아님

### 2. DEF-004 (QA-008, Low) 수정

- `EvidenceVerifier`의 공백 제거 정규식을 `\s+`에서 **`[\s\p{Z}]+`**로 바꿈. NBSP(U+00A0)와 전각 공백(U+3000)도 지움
- **같은 문제가 `SummaryService.appearsInText`(키워드 원문 대조, CODE-007)에도 있어** 같은 Pattern을 함께 쓰도록 고침
- 테스트: EvidenceVerifier는 원문 NBSP·전각 공백 ↔ 인용문 일반 공백, 그 반대 방향, 글자가 다르면 여전히 불일치. SummaryService는 NBSP·전각 공백 키워드 대조

### 3. 테스트 (신규 7개, 기존 1개 기대값 갱신)

| 필수 항목 | 테스트 |
|---|---|
| ① "연차는 며칠인가요?" → 15일 본문이 제목보다 앞 | `search_수량질문이면_동점중_수량표현있는조각이_제목보다앞선다_CODE005a`: 문서 2와 같은 구조에서 순서가 **#3(15일) → #4(5일) → #1(제목) → #2(제1조 목적)** |
| ② 의문사가 없으면 기존 정렬 유지(회귀) | `search_의문사가없으면_기존정렬을_유지한다_회귀`: 같은 동점에서 1·2·3·4 순번 그대로 |
| ③ 불용어만 → NO_EVIDENCE | `search_질문어만있으면_토큰이없어_빈결과` + `QnaServiceTest.ask_질문어만있으면_AI를호출하지않고_NO_EVIDENCE_CODE005a`(`lastPrompt()` null) |
| IDF 효과 | 횟수만 세면 #1과 #3이 동점이지만, IDF를 곱하면 드문 낱말이 있는 #3이 앞섬. 점수 값을 계산식과 비교 |
| 기타 | 토큰화(불용어), 수량 표현 판정, 공용 데이터가 늘어난 데 맞춰 기존 전체 범위 테스트의 기대값을 다시 계산함 |

### 4. 실측 (MySQL, 포트 18080, 이 브랜치의 bootJar)

| 질문 | CODE-005 (개선 전) | CODE-005a (개선 후) |
|---|---|---|
| `[CODE] 연차는 며칠인가요?` (문서 2) | VERIFIED, 근거 **조각 #1**(제목 문단) | VERIFIED, 근거 **조각 #3** "제2조(부여) 1년 이상 근무한 직원에게는 연차 휴가 …"(15일 조항) — 질문 id 40 |
| `[CODE] 며칠 언제 어디인가요?` (전체) | — | **NO_EVIDENCE** (AI 미호출) — 질문 id 41 |

- 첫 시도는 Git Bash curl 인자의 한글 인코딩 문제로 400이었고 저장되지 않음. UTF-8 요청 파일로 다시 보냄
- 서버는 종료함(18080 비어 있음)

### 5. QA 확인 사항

- DEF-004 재검증: `tests/qa/evidence/QA-008/def004_Check.java` 재현 코드
- 정확도 평가(T-Q05) 전에 이 PR이 병합되어야 함(MAIN 지시)
- ④의 "숫자 + 단위" 해석(위 1절)이 평가 문항과 맞는지 확인 바람

---

## [일괄 기록] 2026-12-03~05 CODE 작업 (PR #16·#20·#24·#28·#35·#37·#40, 질문 40·41 인코딩 확인)

> 같은 파일 끝에 덧붙이는 변경이 여러 PR에 동시에 있으면 병합 충돌이 나서, 각 PR에는 기록을 넣지 않고 병합 후 한 번에 적는다(MAIN 승인 방식). 각 PR 본문과 코멘트에도 같은 내용이 있다.

### A. DEF-003 + QA-007 nit — PR #20 (fix/document-title-filename) — QA 승인·병합 완료

- 관련: F-01-01, NFR-03 / TC-F01-E08
- `DocumentService`: 제목이 비면 파일명의 **마지막 `/`·`\` 뒤 이름**에서 확장자를 뗀 값을 쓴다. 그래도 비면 "제목 없음". 직접 입력한 제목은 trim만 한다.
  - 예: `../../evil.txt` → `evil`, `C:\Users\user\보고서.v2.txt` → `보고서.v2`, `dir/.txt` → `제목 없음`
- `DocumentMetadataRequest`: `tagIds`가 빠지거나 null 요소가 있으면 한국어 메시지를 낸다. `GlobalExceptionHandler`는 검증 메시지 앞에 필드명을 붙이지 않는다.
- 테스트: develop 기준 100/100 (신규 1개, 보강 1개)

### B. 질문 40·41 한글 깨짐 관찰 — 결론: 서버 결함 아님

- 관찰(QA): `[CODE]` 질문 40·41의 본문이 DB에서 깨져 보임
- CODE 확인
  - 요청 본문 파일의 바이트가 정상 UTF-8임을 확인함
  - 18080 API로 다시 조회하면 정상 한글이고, 정상인 질문 1과 바이트가 같음(`연차` = `EC 97 B0 EC B0 A8`)
- QA 확인: `SELECT HEX(text)` 결과 40·41 모두 정상 UTF-8. 깨져 보인 원인은 QA가 응답을 CP949 콘솔 파이프로 읽은 것(QA_REPORT 정정됨)
- 참고: 그 전 시도(Git Bash curl 인자로 한글 전달)는 인코딩이 깨져 400이었고 저장되지 않음 → CODE는 이후 UTF-8 요청 파일(`--data-binary @file`)만 씀

### C. CODE-009a OllamaAdapter 선구현 — PR #24 (feature/ollama-integration, #16 위 스택) — QA 승인(실제 Ollama 연결 확인)·병합 완료

- 관련: D-12, D-50(미확정), D-51, NFR-04
- `OllamaAdapter implements AiProvider`
  - `documind.ai.provider=ollama`일 때만 등록됨
  - `RestClient`로 `POST {base-url}/api/generate` `{model, prompt, stream:false, format:"json", options:{temperature:0}}` → `response` 반환
  - 연결 실패·5xx·형식 오류·`response` 누락 → `AI_ERROR`, 읽기 시간 초과 → `AI_TIMEOUT`
  - `model`이 비면 기동 실패와 안내 메시지(`DOCUMIND_AI_MODEL`)
- README 4절: Ollama 전환 방법(모델명은 `<사용자 확정 후>`)
- 테스트: 단독 빌드 119/119 (신규 12개)
  - `OllamaAdapterTest` 9개: MockRestServiceServer로 정상, 요청 형식, 500, 시간 초과, 연결 실패, 누락, Mock과 같은 계약
  - `AiProviderWiringTest` 3개: 설정에 따른 빈 선택, model이 없으면 기동 실패
- jar 실측(18080)
  - model 없음 → exit 1과 안내 메시지
  - model은 있고 Ollama 미설치 → 질문 id 42가 `AI_ERROR`(model=test-model)로 저장됨
- 실제 Ollama 연결: CODE는 미실행. **QA-014가 `exaone3.5:2.4b`로 실제 연결을 확인했다**(MAIN 실측: Q&A JSON 약 3.0초, 형식 정확)
- 테스트 환경 주의: ApplicationContextRunner에는 application.yml 기본값이 없어 `provider`(@NotBlank)를 직접 넣어야 함

### D. FIX-002 — PR #28 (fix/summary-concurrency-model) — QA 승인(동시 요청 44건 중 500 0건)·병합 완료

- **DEF-005 / D-98**: 요약 저장 중 `DataIntegrityViolationException`(document_id UNIQUE)이 나면 먼저 저장된 행을 다시 읽어 덮어쓰고 1회 재시도함. 그래도 실패하면 **409 `SUMMARY_IN_PROGRESS`**. 500은 나지 않음
  - `SummaryServiceConcurrencyTest`(저장소 대역, 결정적): 위반 후 덮어쓰기 / 재시도 실패 시 409 / 정상이면 저장 1회
  - `SummaryConcurrentRequestTest`(실제 H2, 2개 스레드 × 5회, AI 응답 뒤 장벽 대기): 예외 없음, 요약 1행. **5회 모두 "동시 생성 감지" 경로가 실행 로그에 남음**(실제 경합이 발생했음)
- **D-97**: 요약 패널에 "모델: {model}" 표시. 브라우저(18080/15173)에서 "모델: mock" 확인, 콘솔 오류 0건
- README 안내("원문 미확인 키워드도 검색에 사용된다")는 충돌을 피하려고 #16 브랜치에 추가함(fbdfe27). #24에도 merge함
- `SummaryService.appearsInText`의 `\s` 문제는 #17(DEF-004)에서 이미 고침
- 단독 빌드(push 전) 122/122

### E. 병합 상태 정리 작업 (2026-12-05)

- #13: GitHub CONFLICTING → develop을 merge했고 충돌 없음(새 head 3862569). 승인 head(389fdb9)와 비교해 코드 변경 0건 → MAIN 병합
- #17: develop과 #13 새 head를 merge했고 충돌 없음(새 head 5c3604d). 코드 변경 0건, 125/125. **push를 먼저 하고 단독 빌드를 나중에 확인한 순서 실수가 있었음**(결과는 정상, PR 코멘트에 적음)
- 원인 추정: 병합 기준점이 2개(criss-cross merge)라 GitHub 판정과 로컬 merge-tree 결과가 달랐던 것으로 봄

### F. QA-011 반영 — PR #16 (병합 완료)

- DOC-017: 시연 질문 2개 교체("우주정거장은 언제 발사하나요?", "연차휴가 이월 기한은?")
- README 수정
  - 3절: 터미널 2개 명시. 5절: `cd ..` 추가
  - Mock 예시에 PowerShell·CMD 문법 병기
  - 상단 "MAIN 초안" 삭제(D-100)
- 6절 오류 문구는 **직접 재현해서** 실제 문구로 바꿈
  - DB 계정 없음 → `Access denied for user '${DB_USERNAME}'@'localhost'`(처음에 짐작한 "placeholder 미해결"이 아니었음)
  - 백엔드 꺼짐 → Vite proxy가 본문 없는 502를 돌려줘 화면에 "요청에 실패했습니다. (HTTP 502)"가 나옴. 처음 적은 "서버에 연결할 수 없습니다"는 사실과 달랐음 → 이 차이가 FIX-004의 출발점

### G. FIX-003 / DEF-006 (Medium) — PR #35 (fix/pdf-linebreak-search) — QA 승인·병합 완료

- D-99: 검색 점수와 IDF의 df를 셀 때만 Chunk 원문을 소문자로 바꾸고 `[\s\p{Z}]`를 모두 지운 문자열로 셈. 저장·화면 원문과 수량 표현 판정(원문 기준)은 그대로
- 테스트(`KeywordSearchLinebreakTest` 5개): "화학물\r\n질이" ↔ "화학물질", df 계산, NBSP·전각 공백, 영문 띄어쓰기/붙여쓰기, 알려진 한계
- **알려진 한계**: 공백을 지우기 때문에 낱말 경계를 넘는 부분 일치가 생김(예: "출장 비용" → "출장비용"이라 "장비" 질문에 걸림). D-99 채택 시 감수한 범위로 테스트로 기록함
- 단독 빌드(push 전) 137/137. MySQL 실측(18080): "화학물질 피부 접촉" → VERIFIED, 근거는 연구실 안전관리 매뉴얼 p.3(질문 id 92)

### H. FIX-004 — PR #37 (fix/client-unreachable-message)

- 처음에는 MAIN 지시로 보류해 로컬 커밋으로만 두었다. 이후 MAIN이 push를 요청해 PR #37로 올렸다(QA 검증은 정확도 평가 다음)
- `client.js`: 네트워크 오류, 본문에 오류 코드가 없는 502·503·504, 빈 본문 오류 → "서버에 연결할 수 없습니다. 백엔드 실행 상태를 확인해 주세요."(SERVER_UNREACHABLE). 백엔드의 AI_ERROR·AI_TIMEOUT JSON은 그대로 보여 줌
- 테스트: Node 내장 `node:test`로 10개 통과(새 의존성 없음, `npm test`). 브라우저(15173, 백엔드 꺼짐)에서 안내 문구 확인함. README 5·6절 반영본 포함

### I. DEF-007 (Low) — PR #40 (fix/ollama-timeout)

- 현상(QA-014): 실제 Ollama의 읽기 시간 초과가 `AI_ERROR`로 분류됨(요약은 504 대신 502)
- 원인: 응답 본문을 읽는 중의 시간 초과는 `ResourceAccessException`이 아닌 `RestClientException`으로 감싸여 왔는데, 예외 종류로 분기했음
- 수정: `causedByTimeout()`이 원인 사슬 전체에서 `SocketTimeoutException`을 찾아 `AI_TIMEOUT`으로 분류
- 테스트(`OllamaTimeoutTest` 4개)
  - **응답하지 않는 소켓 서버로 실제 시간 초과를 재현**함: 헤더 미수신, 본문 도중 정지
  - 서버가 없으면 연결 실패로 보고 `AI_ERROR` 유지
  - 원인 사슬 탐지
- 회귀 확인: 수정 전 코드로 돌리면 시간 초과 2건이 모두 `AI_ERROR`로 실패함 → **헤더 미수신 경우도 원래 오분류였음**(보고된 범위보다 넓었음)
- 단독 빌드 148/148

### J. README 4절 정리 — 이 PR (chore/code-report-final)

- "ollama는 연동 후 사용 예정", "실제 연결 시험 아직 안 함" → 실제 연결 확인으로 바꿈. 응답 시간은 MAIN 실측 약 3초(CODE는 측정하지 않음)
- 모델명 `exaone3.5:2.4b`(D-50 잠정)를 적고, `ollama pull`과 연결 확인용 `curl /api/tags` 안내
- Windows: Ollama 앱이 이미 백그라운드에서 실행 중일 때 `ollama serve`를 실행하면 나오는 **실제 오류 문구**를 재현해 적음: `Error: listen tcp 127.0.0.1:11434: bind: Only one usage of each socket address ... is normally permitted.` 재현 후에도 기존 Ollama는 계속 응답함(API 200)
- `DOCUMIND_AI_TIMEOUT`(기본 60s, `documind.ai.timeout`을 환경변수로 덮어씀) 설명 추가
- 시간 초과 시 요약 오류 코드(504/502) 문구 정리

### K. 정리

| PR | 내용 | 상태(이 기록 작성 시점) |
|---|---|---|
| #16 | samples·README 실행 방법(+ QA-011, D-97 안내) | 병합 |
| #17 | 검색 품질(D-31a) + DEF-004 | 병합 |
| #20 | DEF-003 + tagIds 메시지 | 병합 |
| #24 | OllamaAdapter(CODE-009a) | 병합 |
| #28 | FIX-002(DEF-005, D-97) | 병합 |
| #35 | FIX-003(DEF-006) | 병합 |
| #37 | FIX-004 | 정확도 평가 다음에 QA |
| #40 | DEF-007 | QA 대기 |

- 알려진 한계: 검색에서 공백을 지우기 때문에 낱말 경계를 넘는 부분 일치가 생길 수 있음(G). 키워드 검색 방식이라 의미가 같은 다른 낱말("며칠" ↔ "15일")은 찾지 못하며, 수량 질문은 정렬 규칙으로만 보완함(D-31a ④)
- CODE 세션의 운영 실수와 교훈: 포트 충돌로 QA 요청을 처리한 사고(CODE-007 직전 기록) → D-96. push를 먼저 하고 단독 빌드를 나중에 확인한 순서 실수 1회(E) → 이후 push 전 단독 빌드를 지킴. README 오류 문구를 짐작으로 적었던 것(F) → 이후 재현해서 적음

## [FIX-005 / D-103·D-104] Q&A 프롬프트 강화 시도 — 미채택 (PR #48 닫힘, 브랜치 보존)

> 결론: 코드 검증은 통과했지만 정확도 평가의 사전 채택 기준(답변 제한 6/6, 환각 0%)을 넘지 못해 병합하지 않았다. NFR-01 최종 결과는 1차(develop 6cc8b54)다. develop의 앱 코드는 이 시도로 바뀌지 않았다.

### 1. 배경
- 1차 실제 모델 평가(QA-016)에서 엄격 정확도가 25.0%였다. 거부의 대부분은 답 내용은 맞는데 "원문에 없는 인용"이어서 INVALID_EVIDENCE가 된 경우였다.
- 검증 기준(D-34·D-35)은 그대로 두고 프롬프트와 파싱만 고치는 방향으로 지시받았다(D-103).

### 2. 커밋 (브랜치 `fix/qna-prompt-quote`, develop 7625673 기준)
| 커밋 | 내용 |
|---|---|
| a0616a4 | FIX-005: 인용 규칙(원문 연속 구절을 그대로 복사, 약 80자 이내, 의역·이어 붙이기 금지), chunkId 규칙, 가상 예시 1개(답할 수 있는 경우)를 프롬프트에 추가 |
| 8d8d92b | FIX-005: chunkId가 숫자 문자열("7")이어도 읽음(파싱만 관대화, 후보 포함 검사는 그대로). 거부 사유와 chunkId·인용문 앞 100자를 로그에 남김 |
| 29408e5 | D-104: "조각에 답이 직접 없으면 반드시 answerable=false" 규칙을 1번으로, 가상 거절 예시 1개 추가. 로그 레벨 분리(사유·chunkId는 INFO, 원문 미리보기는 DEBUG) |

- 예시는 모두 평가셋·샘플과 무관한 가상 주제(시민농장 텃밭, 해양 관측선)이고, 실제 구분자 `[CHUNK …]`는 쓰지 않았다(Mock 파서와 검증 대상에 섞이지 않게). 평가셋에 맞춘 조정은 하지 않았다.
- 테스트: 단독 빌드 155/155(push 전 `git archive` backend·frontend·samples). QA 확인 병합 트리 158/158, Verifier 판정 규칙 불변.
- D-104 단독 빌드 때 처음에 samples를 빼고 풀어서 SampleDocumentsTest 2건이 실패했다. samples를 넣어 다시 빌드해 통과를 확인한 뒤 push했다.

### 3. 평가 결과 (QA-017·QA-017b 실측 인용, CODE는 실제 모델 평가를 하지 않음)
| 지표 | 1차(develop) | 2차(FIX-005) | 3차(+D-104) |
|---|---|---|---|
| 답변 제한 성공률(기준 6/6) | 6/6 | 4/6 | 4/6 |
| 환각률(기준 0%) | 0% | 3.4% | 6.9% |
| 정확도(엄격 20문항, 참고) | 25.0% | 35.0% | 30.0% |

- 정확도는 올랐지만 안전 지표가 퇴행했다. Q24("장비 예약 취소 시 환불")는 거절 규칙과 거절 예시를 넣은 뒤에도 3회 모두 지어낸 답이 VERIFIED였다. 근거로 든 연체 조항이 원문에 실제로 있어 인용 검증을 통과했기 때문이다.
- D-104의 가설("답하는 예시만 있어서 거절을 덜 한다")은 3차에서 확인되지 않았다. 2.4B 모델은 프롬프트 지시만으로 거절 경향을 안정적으로 되찾지 못했다.

### 4. 배운 점 / 남는 한계
- 현재 검증은 인용문이 원문에 있는지만 확인하고, 그 인용이 답을 뒷받침하는지는 확인하지 않는다. 1차의 안전 지표(6/6, 0%)도 Q24·Q28이 형식 오류·인용 불일치로 숨겨져서 나온 결과라 이 한계와 함께 읽어야 한다(QA-017b 권고).
- 프롬프트 수정은 정확도와 안전 지표가 서로 반대로 움직일 수 있었다. 그래서 채택 기준을 평가 전에 고정한 것(D-104)이 판단 근거가 되었다.
- 남은 INVALID 원인(3차): 인용 변형 17, 후보 밖 chunkId 9, chunkId 오지정 9, quote 누락 3. 후보 재매칭은 D-34 설계 변경이라 시도하지 않았다.

### 5. PR 상태 갱신 (일괄 기록 K 표 이후)
| PR | 내용 | 상태 |
|---|---|---|
| #37 | FIX-004 | 병합 |
| #40 | DEF-007 | 병합 |
| #41 | CODE 일괄 기록·README 4절 | 병합 |
| #48 | FIX-005 + D-104 | 닫힘(미병합, 브랜치 보존) |
