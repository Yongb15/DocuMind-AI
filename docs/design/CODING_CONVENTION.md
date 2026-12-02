# 코딩 규칙 (Coding Convention) v0.1

> 관리: MAIN. 요약본은 `CLAUDE.md` 7절. 이 문서가 상세 기준이며 QA 코드 리뷰의 점검 기준이다.

## 1. 공통
- 인코딩 UTF-8, 줄바꿈 LF, 파일 끝 개행 1개.
- 주석·커밋 메시지·로그 메시지는 한국어. 주석은 "왜"를 설명할 때만 쓴다. 코드와 같은 내용을 되풀이하지 않는다.
- 비밀정보(DB 비밀번호, API 키)는 코드·설정 파일에 쓰지 않고 환경변수로 받는다.
- 매직 넘버 금지: 청크 길이(800), 검색 개수(5) 같은 값은 설정(`application.yml`의 `documind.*`) 또는 상수로 둔다.

## 2. Java (Backend)
| 항목 | 규칙 | 예 |
|---|---|---|
| 패키지 | 소문자 단수 | `com.documind.extraction` |
| 클래스·인터페이스·enum | PascalCase, 명사. 인터페이스에 `I` 접두사 금지 | `TextExtractor`, `OllamaAdapter` |
| 메서드 | camelCase, 동사로 시작 | `createExtractor()`, `verify()` |
| 변수·필드 | camelCase, 축약 금지(`doc` ✗ → `document`) | `chunkText` |
| 상수 | UPPER_SNAKE_CASE, `static final` | `MAX_CHUNK_LENGTH` |
| 역할 접미사 | `Controller`, `Service`, `Repository`, `Request`/`Response`(DTO), `Exception` | `QuestionRequest` |
| 들여쓰기 | 스페이스 4칸, 탭 금지 | |
| 중괄호 | K&R(여는 중괄호 같은 줄). `if`/`for` 본문이 한 줄이어도 중괄호 사용 | `if (x) {` |
| 공백 | 키워드·연산자 앞뒤 1칸(`if (a == b)`), 메서드명과 `(` 사이 공백 없음, 쉼표 뒤 1칸 | |
| 줄 길이 | 120자 이내 | |
| import | 와일드카드(`*`) 금지 | |
| 주입 | 생성자 주입만 사용(`@Autowired` 필드 주입 금지), 필드는 `private final` | |
| 계층 | Controller는 DTO만 주고받는다. Entity를 응답으로 반환 금지. Repository는 Service에서만 호출 | |
| 예외 | 업무 예외는 `DocuMindException` 하위 클래스 + `ErrorCode` enum, `@RestControllerAdvice`에서 `{code, message}`로 변환. 예외를 삼키지 않는다 | `UnsupportedFileTypeException` |
| 트랜잭션 | Service 메서드에 `@Transactional`, 조회는 `readOnly = true` | |
| 테스트 | 클래스명 `대상클래스Test`, 메서드명 `메서드_상황_기대결과`(한글 허용), Given-When-Then 주석 | `verify_인용문이원문에없으면_INVALID_EVIDENCE()` |

## 3. JavaScript / React (Frontend)
| 항목 | 규칙 |
|---|---|
| 컴포넌트 | 함수형 컴포넌트, PascalCase, 파일명 = 컴포넌트명 `.jsx` (`DocumentList.jsx`) |
| 페이지 | `src/pages/`, 공통 컴포넌트 `src/components/`, API 호출 `src/api/` (fetch 래퍼 1개) |
| 변수·함수 | camelCase, 이벤트 핸들러는 `handle` 접두사(`handleSubmit`), Props 콜백은 `on` 접두사(`onDelete`) |
| 상수 | UPPER_SNAKE_CASE |
| 들여쓰기 | 스페이스 2칸 |
| 문자열 | 큰따옴표, 템플릿은 백틱 |
| 세미콜론 | 사용 |
| State 갱신 | 이전 값 기반이면 함수형 업데이트(`setItems((previous) => …)`) |
| 리스트 key | DB id 사용, 배열 index 금지 |
| AI 결과 표시 | AI 결과 컴포넌트에는 반드시 "AI 생성" 배지와 검증 상태 표시 |

## 4. SQL / DB
- 테이블·컬럼은 snake_case 단수(`answer_evidence`), PK는 `id BIGINT AUTO_INCREMENT`, FK는 `{참조테이블}_id`.
- 스키마는 JPA 엔티티 기준(`ddl-auto`는 개발 `update`, 제출 전 `validate` 검토).

## 5. Git·파일
- 커밋 메시지 형식: `[F-0x] 요약` 또는 `[DOC]`, `[TEST]`, `[FIX D-xx]` (git 사용 시).
- `node_modules/`, `build/`, `dist/`, `.env`, `application-local.yml`은 제외.
