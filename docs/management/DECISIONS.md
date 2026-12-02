# DECISIONS — 설계·기술 의사결정

> 관리: MAIN. **기준선(Baseline) = `docs/deliverables/01~03 *.docx` v0.1** (사용자 작성 검토용 초안).
> 상태: **확정**(사용자 지시 또는 기준선 문서에 명시) / **제안**(MAIN 제안, 사용자 검토 대기 — CODE는 제안값을 기본값으로 구현하되 설정·상수로 분리) / **미확정**(정보 부족, 구현 보류).
> **2026-12-02 사용자 승인**: "제안" 항목은 기본값으로 진행 승인됨(세부 검토 전 — 사용자가 이후 변경 가능, 변경 시 설정값으로 반영). 미확정 항목(D-50, D-73 계정, D-81)은 그대로 미확정.
> 2026-12-02 v2: CODE_REPORT의 충돌 C-1~C-11, 미정 Q-1~Q-7을 반영해 전면 개정. 이전 판의 AiClient/PARTIAL/줄 번호/오버랩 안은 폐기.

## A. 범위·스택
| ID | 결정 | 상태 | 근거 |
|---|---|---|---|
| D-01 | 과제 10번, 프로젝트명 DocuMind AI | 확정 | 역할 정의서, 01 docx |
| D-02 | React+Vite / Java 21·Spring Boot 3.x·Gradle Wrapper·Spring Data JPA / MySQL 8 / PDFBox 3.x / JUnit 5 / PlantUML | 확정 | 역할 정의서 |
| D-03 | 필수 F-01~F-05. 임베딩 RAG·벡터 DB·비교 요약·퀴즈 제외. **문서 삭제·대시보드는 선택 기능**(필수 완료 후) | 확정 | 역할 정의서, 02 docx |
| D-04 | 로그인·권한 제외. 관리자/이용자는 업무 역할 구분만 | 확정 | 02·03 docx |
| D-05 | 원본 파일 영구 보관 안 함(텍스트·Chunk만 저장) | 확정 | 03 docx 5절 |

## B. 아키텍처·패턴
| ID | 결정 | 상태 | 근거 |
|---|---|---|---|
| D-10 | 클라이언트-서버 + 서버 3계층(Controller/Service/Repository), 문서 처리는 파이프-필터(업로드→추출→분할→저장, 요약은 별도 요청) | 확정 | 03 docx 1절 |
| D-11 | 백엔드 패키지: `controller`, `service`, `domain`, `repository`, `ai`, `extraction`, `search` (+ `dto`, `config`, `exception`은 보조) | 확정(보조 3개는 제안) | 03 docx 개발 관점 |
| D-12 | **Adapter**: `AiProvider`(인터페이스) ← `OllamaAdapter`, `MockAiProvider`. PDFBox도 `PdfTextExtractor`가 감싸 `TextExtractor`로 노출 | 확정(AI) / 제안(PDFBox 측 설명) | 역할 정의서, 03 docx 그림1, 안내서 |
| D-13 | **Factory Method**: 추상 `TextExtractorCreator.createExtractor()` + `PdfExtractorCreator`/`TxtExtractorCreator`. 확장자→Creator 선택은 `ExtractorCreatorRegistry`(Map 기반) | 패턴 적용은 확정 / 클래스 구조는 제안 | 역할 정의서. if/else 팩토리가 아닌 GoF 구조로 설명과 구현 일치 |
| D-14 | **Strategy**: `SearchStrategy` ← `KeywordSearchStrategy`(유일한 구현). 임베딩 전략은 구현하지 않음 | 확정 | 역할 정의서. 요약 방식 Strategy는 오버엔지니어링으로 미적용 |

## C. 문서 처리 (F-01)
| ID | 결정 | 상태 | 근거 |
|---|---|---|---|
| D-20 | 허용 확장자 `.pdf`, `.txt`. TXT는 UTF-8 | 확정(형식) / 제안(인코딩) | 02 docx F-01-01 |
| D-21 | 업로드 최대 크기 **20MB** (`spring.servlet.multipart.max-file-size`, 설정값) | 제안 | 03 docx는 크기 검사만 명시, 값 없음 |
| D-22 | 분할: PDF는 페이지별, TXT는 빈 줄 기준 문단별 추출 후 **최대 800자**로 분할, **오버랩 없음**. 순번(sequence)·위치(page 또는 paragraph) 보존 | 확정(800은 초기값) | 03 docx 6절 |
| D-23 | 빈 파일·추출 텍스트 없음(스캔 PDF 포함)은 거부, 오류 코드로 구분 | 확정 | 02 docx F-01-02 |

## D. 검색·Q&A (F-03, F-04)
| ID | 결정 | 상태 | 근거 |
|---|---|---|---|
| D-30 | Q&A 근거 검색: 질문 토큰과 Chunk 일치 점수로 **상위 5개**, **점수 0이면 AI 미호출** → `NO_EVIDENCE` | 확정 | 03 docx 6절 |
| D-31 | 토큰화: 공백 분리, 2글자 이상, 흔한 조사 접미사 제거(목록은 상수). 점수 = 토큰별 등장 횟수 합 | 제안 | "한국어 검색 품질은 실험 후 조정" |
| D-32 | Q&A 범위: `POST /api/questions {question, documentId?}` — documentId 없으면 전체 문서. question 테이블에 `document_id`(NULL 허용) 추가 | 제안 | CODE Q-1. 기준선 ERD에 컬럼 추가 필요 |
| D-33 | AI 응답 JSON: `{"answerable": bool, "answer": string, "evidence": [{"chunkId": number, "quote": string}]}` | 확정(구조) / 제안(필드명) | 03 docx 9절 |
| D-34 | 답변 상태 4종: `VERIFIED`(근거 형식·인용 검증 통과) / `NO_EVIDENCE`(검색 점수 0, 또는 AI가 answerable=false, 또는 evidence 비어 있음) / `INVALID_EVIDENCE`(chunkId가 검색 결과에 없거나 quote가 해당 Chunk 원문에 없음 — **하나라도** 불일치) / `AI_ERROR`(호출 실패·시간 초과·JSON 파싱 실패). VERIFIED 외에는 답변 본문을 노출하지 않고 안내 문구 표시 | 확정(상태값) / 제안(판정 세부) | 03 docx 5절. VERIFIED는 의미적 정답 보장이 아님 |
| D-35 | quote 일치 판정: 연속 공백을 1칸으로 정규화한 뒤 부분 문자열 포함 여부 | 제안 | |
| D-36 | 모든 질의는 상태와 무관하게 이력 저장(AI_ERROR 포함) | 확정 | 02 docx F-05-01 |
| D-37 | 문서 검색: `GET /api/documents?keyword=&categoryId=&tagId=` (제목·요약 키워드 대상, 조건 AND 결합) | 제안 | CODE Q-4 |
| D-38 | 분류·태그 변경: `PATCH /api/documents/{id}/metadata {categoryId|null, tagIds[]}` — 태그는 `/api/tags`로 먼저 등록 | 제안 | 03 docx API, CODE Q-4 |

## E. AI 요약 (F-02)
| ID | 결정 | 상태 | 근거 |
|---|---|---|---|
| D-40 | `POST /api/documents/{id}/summary`로 생성/재생성(덮어쓰기), 동기 호출 | 확정 | 03 docx |
| D-41 | 요약 실패 시 저장하지 않고 오류 응답(기존 요약 유지), 재시도 가능 | 제안 | CODE Q-3 |
| D-42 | 키워드 원문 대조: `keywords_json`을 `[{"keyword":"…","foundInText":true}]` 형식으로 저장, 원문에 없는 키워드는 화면에 "원문 미확인" 표시 | 제안(선택 우선순위) | 공고문 "원본 데이터 대조" 검증 장치 보강. 스키마 변경 없음 |
| D-43 | 요약 입력이 길면 앞부분부터 설정 길이(초기 6,000자)까지만 사용 | 제안 | 모델 컨텍스트 미확정 |

## F. AI 실행 환경
| ID | 결정 | 상태 | 근거 |
|---|---|---|---|
| D-50 | Ollama + LG EXAONE 계열 | **미확정** | 사용자 노트북 실행 테스트 후 확정. Ollama 미설치(2026-12-02 확인) |
| D-51 | 설정 `documind.ai.provider=mock|ollama`, `documind.ai.model`, `documind.ai.base-url`(기본 http://localhost:11434), `documind.ai.timeout`(초기 60s) | 제안 | |
| D-52 | Mock 결과는 `model="mock"`으로 저장하고 화면에 "테스트용(Mock) 결과" 배지 표시. 모든 AI 결과에 "AI 생성" 표시 | 제안 | CODE Q-2, 공고문 3.3 |
| D-53 | API 키·DB 비밀번호는 환경변수(`DB_USERNAME`, `DB_PASSWORD`)로만 주입, 저장소에 커밋 금지 | 확정 | 02 docx NFR-03 |

## G. 비기능 목표 (기준선 값)
| ID | 결정 | 상태 |
|---|---|---|
| D-60 | NFR-01 정확성: 정답 질문 20개 이상, 정확도 85% 이상 목표, 근거 표시율 별도 측정 | 확정(목표는 제안값) |
| D-61 | NFR-02 성능: 5MB 이하 텍스트 기반 문서 추출·저장 5초 이내(AI 제외), 실제 노트북 측정 | 확정(목표는 제안값) |
| D-62 | NFR-03 보안성 / NFR-04 변경용이성 — 02 docx 그대로 | 확정 |

## H. 개발·테스트 환경
| ID | 결정 | 상태 | 근거 |
|---|---|---|---|
| D-70 | Java 21은 Gradle toolchain(`languageVersion = 21`)으로 지정 | 제안 | 기본 JAVA_HOME=17 |
| D-71 | 테스트 DB: 단위·슬라이스 테스트는 H2(MySQL 모드, test 스코프), 통합 확인은 로컬 MySQL `documind` | 제안 | CODE Q-5 |
| D-72 | 프론트 라우팅에 `react-router-dom` 도입 승인 | 제안 | CODE Q-6, 화면 6개 |
| D-73 | DB 이름 `documind`, 전용 계정 `documind`@`localhost`(documind DB 권한만). 접속 정보는 `backend/application-local.yml`(git·제출 ZIP 제외, 사용자가 직접 작성)에서 읽고, 없으면 환경변수 `DB_USERNAME`/`DB_PASSWORD` 사용. 저장소에는 `application-local.yml.example`만 둔다 | 확정(방식) | 실행 중인 세션은 setx 환경변수를 상속받지 못하므로 파일 방식을 우선. **2026-12-02 실제 상태**: 사용자가 로컬 파일에 root 계정을 설정(전용 계정 미생성). 로컬 개발은 root로 진행하고, 제출 ZIP에 `application-local.yml`이 포함되지 않도록 T-M15에서 확인한다. DB `documind`(utf8mb4)는 MAIN이 사용자 진행 지시("ㄱㄱ")에 따라 생성 |
| D-74 | Ollama 호출은 Spring `RestClient`, 추가 AI 라이브러리·Lombok·MapStruct·Swagger 미사용 | 제안 | CODE_REPORT 5절 |

## I. 문서·제출
| ID | 결정 | 상태 | 근거 |
|---|---|---|---|
| D-80 | ①~③은 docx 기준선을 수정해 v0.2로 갱신(패턴·패키지·추가 컬럼 반영). ④⑤는 `docs/design`에서 MD+PlantUML로 작성 후 PDF/PNG로 변환 | 제안 | 공고문 형식 요건 |
| D-81 | 학번 **202607909**, 이름 김용빈. ZIP명 `202607909_김용빈_융합SW_기말대체과제.zip` | 확정 | 2026-12-02 사용자 확인. 01 docx 표지 기입 완료 |
