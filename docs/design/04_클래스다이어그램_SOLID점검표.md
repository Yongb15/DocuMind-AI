# ④ 클래스 다이어그램 및 SOLID 점검표 (초안 v0.1, 2026-12-02)

- 다이어그램: 원본은 `diagrams/class-diagram.puml`, 렌더링 결과는 `diagrams/png/class-diagram.png`(PlantUML 1.2024.7, smetana 레이아웃).
- 기준: 03 시스템설계서 v0.1(ERD·패키지)과 DECISIONS v2.
- 범위: 핵심 클래스만 그렸다. DTO·예외·설정 클래스는 생략했다.
- **구현 후 실제 코드와 대조해 갱신해야 한다**(설계-구현 일치 요건).
- **v0.3(2026-12-03) 1차 대조**: develop에 병합된 F-01·F-04 코드와 맞췄다(CODE_REPORT P-2, P-4, D-3, E-2).
  - 반영: `Summary.keywords : List<KeywordItem>`, `ChunkDraft`, `PromptMarkers`, `AiProviderException`, Repository 3개(Category·Tag·Summary), `DocumentSpecifications`, `SummaryKeywords`, `DocumentService.search()` 반환 타입
  - 미구현 클래스는 `<<예정>>`으로 표시했다: QnaService, PromptBuilder, EvidenceVerifier, SearchStrategy 계열, SummaryService, OllamaAdapter, QuestionController
  - `MockAiProvider.lastPrompt()`도 CODE-005에서 추가할 예정이다.
  - 최종 대조는 T-M11(12/7)에서 한다.

## 1. 관계 유형 구분
| 관계 | 표기 | 적용 예 | 판단 근거 |
|---|---|---|---|
| 상속(Generalization) | `--|>` 실선 + 빈 삼각형 | `PdfExtractorCreator`, `TxtExtractorCreator` → `TextExtractorCreator` | 추상 Creator의 팩토리 메서드를 재정의한다 |
| 실체화(Realization) | `..|>` 점선 + 빈 삼각형 | `PdfTextExtractor`→`TextExtractor`, `OllamaAdapter`·`MockAiProvider`→`AiProvider`, `KeywordSearchStrategy`→`SearchStrategy` | 인터페이스 구현 |
| 연관(Association) | `-->` | `QnaService → SearchStrategy`, `QnaService·SummaryService → AiProvider`(생성자 주입 필드), `AnswerEvidence → Chunk`, `Question → Document`(범위), `Document → Category`(분류) | 객체가 다른 객체를 필드로 오래 참조한다. 분류는 문서를 "부분으로 모으는 전체"가 아니라 문서가 참조하는 속성이므로 집합이 아닌 연관으로 표기 |
| 집합(Aggregation) | `o--` 빈 마름모 | `Document ◇— Tag` (문서=전체, 태그=부분) | 문서가 삭제돼도 태그는 다른 문서와 공유되므로 남는다(독립 생명주기) |
| 구성(Composition) | `*--` 채운 마름모 | `Document ◆— Chunk`, `Document ◆— Summary`, `Question ◆— Answer`(1:1, D-36), `Answer ◆— AnswerEvidence` | 전체가 삭제되면 부분도 함께 삭제된다(JPA cascade·orphanRemoval) |
| 의존(Dependency) | `..>` | `TextExtractorCreator ..> TextExtractor`(생성), `PdfTextExtractor ..> PDDocument`(PDFBox), `QnaService ..> PromptBuilder` | 메서드 안에서 잠깐 사용하거나 생성만 한다 |

> 검토 필요: `AnswerEvidence → Chunk`는 연관으로 표기했다. 선택 기능인 문서 삭제를 구현하면 근거 Chunk가 사라질 수 있으므로, 그때 FK 처리(ON DELETE SET NULL 또는 삭제 금지)를 결정해야 한다.

## 2. SOLID 점검표
| 원칙 | 점검 대상 | 판정 | 내용 |
|---|---|---|---|
| SRP 단일 책임 | `QnaService` | **위반 의심 → 개선** | 아래 3.1 |
| SRP | `DocumentService` | 준수(설계상) | 추출은 `TextExtractor`, 분할은 `TextChunker`가 맡고 DocumentService는 흐름 조정과 저장만 한다 |
| OCP 개방-폐쇄 | 파일 형식 추가 | **위반 의심 → 개선** | 아래 3.2 |
| OCP | 검색 방식 추가 | 준수(설계상) | `SearchStrategy` 구현을 추가하면 되고 `QnaService`는 수정하지 않는다 |
| LSP 리스코프 치환 | `MockAiProvider` ↔ `OllamaAdapter` | 확인 필요(테스트) | 두 구현 모두 같은 JSON 형식 문자열을 반환하고 실패 시 같은 예외(`AiProviderException`)만 던져야 한다. QA 계약 테스트로 확인한다 |
| ISP 인터페이스 분리 | `AiProvider` | 준수(설계상) | `generate(prompt)`, `modelName()` 두 메서드만 둔다. 요약·답변·임베딩 메서드를 인터페이스에 나열하지 않는다(임베딩은 범위 밖) |
| DIP 의존 역전 | `QnaService`, `SummaryService` | 준수(설계상) | 구체 클래스(`OllamaAdapter`, `RestClient`)가 아닌 `AiProvider`, `SearchStrategy` 인터페이스에 의존하고 생성자 주입을 받는다 |

"준수(설계상)"는 설계 문서 기준의 판정이다. 구현 후 QA 코드 리뷰로 다시 확인한다.

## 3. 위반 의심 지점과 개선
### 3.1 SRP — QnaService의 책임 과다
- **개선 전(초기 구상)**: 하나의 `QnaService.ask()`가 다섯 가지를 모두 처리한다. 검색 점수 계산, 프롬프트 문자열 조립, Ollama HTTP 호출, JSON 파싱과 근거 검증, 이력 저장이다. 그러면 프롬프트 문구를 바꾸든 검증 규칙을 바꾸든 AI 서버를 바꾸든, 변경 이유가 생길 때마다 같은 클래스를 고쳐야 한다.
- **개선 후**:
  - 검색은 `SearchStrategy`로 나눈다.
  - 프롬프트 조립은 `PromptBuilder`로 나눈다.
  - AI 호출은 `AiProvider`로 나눈다.
  - 근거 검증은 `EvidenceVerifier`로 나누고, 결과는 `VerificationResult`로 받는다.
  - `QnaService`는 흐름 조정과 트랜잭션 저장만 맡는다.
- **효과**: `EvidenceVerifier`를 AI 없이 단독으로 단위 테스트할 수 있다(위조 chunkId, 원문에 없는 quote 등).

### 3.2 OCP — 파일 형식 분기
- **개선 전**: `DocumentService`가 직접 형식을 분기한다.
  ```java
  if (ext.equals("pdf")) { /* PDFBox 코드 */ }
  else if (ext.equals("txt")) { /* 읽기 코드 */ }
  ```
  DOCX·HWP를 추가할 때마다 Service를 고쳐야 한다.
- **개선 후**: 추출 로직은 `TextExtractorCreator`를 확장해 `XxxExtractorCreator`·`XxxTextExtractor`를 추가하는 것으로 확장된다. 기존 추출기와 `DocumentService`는 수정하지 않는다.
  - 단, 형식 목록(`FileType` enum, 허용 확장자 설정)은 한 곳에서 수정해야 한다.
  - 개선 여지: 허용 확장자를 Registry에 등록된 Creator 목록에서 만들면 수정 지점을 더 줄일 수 있다.
  - Factory Method의 자세한 내용은 ⑤에 있다.
