# CODE_TASK — CODE 작업 지시서

> 작성: MAIN. CODE는 이 파일을 수정하지 않는다. 결과는 `CODE_REPORT.md`에, AI 활용은 `docs/ai-log/CODE_LOG.md`에 기록한다.
> 설계 기준: `docs/deliverables/02·03 *.docx`(기준선) + `docs/management/DECISIONS.md` v2(우선) + `docs/design/04·05·CODING_CONVENTION`.

---

## [CODE-001] CODE_REPORT(CODE-000) 회신 — 충돌·미정 사항 처리 결과
- **C-1~C-11**: DECISIONS v2로 정리했다. 기준선 docx를 따르고, 이전 DECISIONS의 AiClient/PARTIAL/줄 번호/오버랩 안은 폐기했다.
  - C-1: `AiProvider` / `OllamaAdapter` / `MockAiProvider` (D-12)
  - C-2·3: `VERIFIED` / `NO_EVIDENCE` / `INVALID_EVIDENCE` / `AI_ERROR`. 판정 세부는 D-34, AI_ERROR도 이력에 저장한다(D-36).
  - C-4·5: PDF는 페이지, TXT는 빈 줄 기준 문단. 최대 800자, 오버랩 없음. 컬럼은 `sequence`, `page`, `paragraph` (D-22)
  - C-6: 상위 5개, 점수 0이면 AI를 호출하지 않는다 (D-30)
  - C-7: 업로드 크기 20MB는 설정값 (D-21, 제안)
  - C-8: 키워드 대조 결과는 `keywords_json`에 `foundInText`로 저장한다 (D-42, 선택 우선순위)
  - C-9: 문서 삭제는 선택 기능 (D-03)
  - C-10: 패턴 3종 — 패턴 구조는 05 문서, 클래스 목록은 `04`의 `class-diagram.puml`을 따른다
  - C-11: AI 응답 JSON은 `{answerable, answer, evidence:[{chunkId, quote}]}` (D-33)
- **Q-1~Q-7**: Q-1은 D-32, Q-2는 D-52, Q-3은 D-41, Q-4는 D-37·38, Q-5는 D-71(H2 test 스코프 승인), Q-6은 D-72(react-router-dom 승인), Q-7은 D-73(DB `documind`, 계정은 환경변수 `DB_USERNAME`/`DB_PASSWORD`. 값은 사용자가 제공).
- **"제안" 상태 항목의 처리 원칙**: 기본값으로 구현하되 숫자와 규칙은 설정이나 상수로 분리한다. 사용자가 값을 바꾸면 설정만 수정한다.

---

## [CODE-002] 개발 골격 구성 (WBS 3.1, T-C01)
- **착수 조건**: ✅ 사용자 승인 완료(2026-12-02, PROJECT_STATUS 2절) → **지금 착수**.
  - MySQL 계정은 아직 제공되지 않았다(T-U04). 빌드와 테스트는 H2(test 스코프)로 진행한다. `application.yml`은 환경변수(`DB_USERNAME`/`DB_PASSWORD`)를 참조하도록만 작성한다.
  - MySQL 실제 기동 확인은 계정을 받은 뒤 별도 단계로 진행하고, REPORT에 "미실행"으로 표시한다.
  - 계정·비밀번호를 추측하거나 root 계정을 시도하지 않는다.
  - **DB 접속 설정(D-73 갱신)**: `application.yml`에 `spring.config.import: optional:file:./application-local.yml`(실행 위치 backend/ 기준)을 넣는다. 우선순위는 로컬 파일, 그다음 환경변수 `DB_USERNAME`/`DB_PASSWORD`다.
    - 저장소에는 `backend/application-local.yml.example`(값은 자리표시자)만 둔다.
    - `.gitignore`에 `application-local.yml`을 추가한다.
    - 사용자가 실제 파일을 만들면 MySQL 기동 확인을 진행한다.
- **작업**
  1. `backend/`: Spring Boot 3.x, Gradle Wrapper, Java 21 toolchain(D-70)
     - 의존성: web, data-jpa, validation, mysql-connector-j(runtime), pdfbox 3.x, test(+H2 test 스코프). 이 외 라이브러리를 추가하려면 승인이 필요하다.
     - 패키지: `com.documind.{controller,service,domain,repository,ai,extraction,search,dto,config,exception}` (D-11)
     - `application.yml`: DB 접속은 환경변수로 받는다. `documind.chunk.max-length=800`, `documind.search.top-k=5`, `documind.ai.provider=mock`, `documind.ai.model`, `documind.ai.base-url`, `documind.ai.timeout=60s`, 업로드 20MB
     - 공통 예외: `DocuMindException` + `ErrorCode` + `@RestControllerAdvice` → `{code, message}`
     - `AiProvider` 인터페이스와 `MockAiProvider`(고정 규칙으로 JSON을 반환. 예: 첫 번째 후보 Chunk의 앞 30자를 quote로 반환)
     - JPA 엔티티 9개. 03 docx ERD에 `question.document_id`(NULL 허용)를 추가한다.
  2. `frontend/`: Vite + React(JavaScript), react-router-dom, `src/{pages,components,api}`. 빈 화면 6개와 라우팅(문서 목록·등록·상세·질의응답·이력·분류태그)
  3. 빌드·테스트 명령을 확정하고 CODE_REPORT에 기록한다. CLAUDE.md 9절 반영은 MAIN이 한다.
- **완료 기준**: `./gradlew build`(테스트 포함, H2) 성공, 프론트 `npm run build` 성공. 실행 로그 요지를 REPORT에 남긴다.
  - MySQL에 테이블이 생성되는지는 계정을 받은 뒤 확인한다.
- **CODE-002가 끝나면** 대기하지 말고 바로 CODE-003(F-01)로 진행한다. 각 단계가 끝날 때마다 REPORT를 갱신한다.

## [CODE-003 이후] 기능 구현 순서 (CODE-002 완료 후 MAIN이 상세 지시 갱신)
| 순서 | ID | 기능 | 핵심 요구 | 필수 단위 테스트 |
|---|---|---|---|---|
| 1 | CODE-003 | F-01 업로드 | Factory Method 구조(05 1절), 빈 파일·스캔 PDF·확장자 거부, PDF 페이지·TXT 문단 위치, 800자 분할, 트랜잭션 저장 | TextChunker 경계, Registry 미지원 형식, 빈 텍스트 예외 |
| 2 | CODE-004 | F-04 분류·태그·검색 | metadata PATCH, 사용 중인 분류 삭제 409(삭제 기능 구현 시), keyword·categoryId·tagId AND 검색 | 조건 조합 검색 |
| 3 | CODE-005 | F-03 Q&A | KeywordSearchStrategy(D-31), PromptBuilder, EvidenceVerifier(D-34·35), 상태 4종 | **EvidenceVerifier**: 정상 / 검색 밖 chunkId / 원문에 없는 quote / 빈 evidence / answerable=false / 깨진 JSON |
| 4 | CODE-006 | F-05 이력 | 모든 상태 저장, 최신순·문서별 조회, 상세 | 저장·조회 |
| 5 | CODE-007 | F-02 요약 | 동기 생성·덮어쓰기, 실패 시 기존 유지, 키워드 원문 대조, "AI 생성" 표시 | 키워드 대조 |
| 6 | CODE-008 | 샘플·README | `samples/`에 직접 작성한 가상 기관 문서(PDF 2개 이상, TXT 3개 이상), README 실행 가이드 | — |
| 7 | CODE-009 | OllamaAdapter | 모델 확정(D-50) 후. `RestClient`, `format:"json"`, 타임아웃이 나면 AI_ERROR | Mock↔Ollama 계약 동일성 |

## 공통 준수 사항
- CLAUDE.md, CODING_CONVENTION.md를 준수한다. 설계와 다르게 구현해야 하면 **먼저** REPORT에 "설계 변경 제안"으로 올리고 진행 여부를 MAIN에 확인한다.
- 실행하지 않은 테스트를 "통과"로 쓰지 않는다. 실행한 명령과 결과 요지를 REPORT에 남긴다.
- 실제 개인정보, 기관 자료, 저작권이 있는 문서는 사용하지 않는다.
