# QA_TASK — QA 검증 지시서

> 작성: MAIN. QA는 이 파일을 수정하지 않는다. 결과는 `QA_REPORT.md`, 결함은 `DEFECTS.md`(QA 관리), 테스트 자산은 `tests/qa/`·`docs/qa/`, AI 활용은 `docs/ai-log/QA_LOG.md`에 기록한다.
> QA는 **소스코드와 MAIN 문서를 수정하지 않는다**. 독립 검증이 목적이므로 MAIN의 판정("준수(설계상)" 등)을 그대로 믿지 말고 원문(공고문·안내서)과 대조한다.

---

## [QA-001] 설계 산출물 독립 리뷰 (T-Q01) — 지금 착수 가능
- **대상**: `docs/deliverables/01~03 *.docx`(v0.1 기준선), `docs/management/DECISIONS.md` v2, `docs/design/04_*`, `05_*`, `CODING_CONVENTION.md`, `diagrams/class-diagram.puml`, `CLAUDE.md`
- **기준**: `references/기말고사_대체과제_공고문.pdf` 3.2절·4절·7절 체크리스트, `references/PBL_프로젝트주제_안내서.pdf` 과제 10
- **점검 항목**
  1. 공고문 체크리스트의 산출물 항목별 충족 여부(충족 / 부분 / 미충족 + 근거 위치)
  2. 문서 간 일관성: docx ↔ DECISIONS ↔ 04 클래스 다이어그램 ↔ 05 패턴 설명(클래스명, 상태값, 컬럼명, API)
  3. 클래스 다이어그램의 6가지 관계 표기가 UML 의미에 맞는지(특히 집합과 구성 구분의 근거)
  4. SOLID 점검표의 "위반 의심 지점과 개선"이 실제 위반 사례로 설득력이 있는지
  5. 테스트할 수 없거나 모호한 요구사항(수용 기준이 없는 F-xx, 측정할 수 없는 NFR)
- **산출물**: `QA_REPORT.md`의 [QA-001] 절. 항목마다 PASS / 개선 권고 / 결함. 문서 결함은 `DEFECTS.md`에 `DOC-xxx`로 등록한다.

## [QA-002] 테스트 계획·테스트 케이스 초안 (T-Q02)
- **위치**: `docs/qa/TEST_PLAN.md`, `docs/qa/TEST_CASES.md`(최종 ⑦ 산출물의 원본)
- **요구**
  - F-01~F-05 **각각 정상 1개 이상, 예외 1개 이상**(공고문 최소 요건). 권장은 기능당 3~5개
  - TC 형식: `TC-F01-01 | 요구 ID | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID`
  - "실제 결과"와 "판정"은 **실행 전까지 비워 둔다**(미실행 표시)
  - 반드시 포함할 예외: 미지원 확장자, 빈 파일, 20MB 초과, 스캔(텍스트 없음) PDF, 검색 점수 0 질문 → NO_EVIDENCE, 위조 chunkId → INVALID_EVIDENCE, 원문에 없는 quote → INVALID_EVIDENCE, AI 호출 실패 → AI_ERROR 이력 저장, 사용 중인 분류 처리
  - 자동화 가능한 것(JUnit, API 호출 스크립트)과 수동 확인(화면)을 구분한다
- **NFR 검증 방법**: NFR-02 측정 절차(문서 크기, 측정 지점, 반복 횟수), NFR-04 Mock↔Ollama 교체 확인 절차

## [QA-003] AI 정확도 평가셋 설계 (T-Q03)
- **위치**: `tests/qa/eval/`
- **요구**
  - 정답이 알려진 질문 **20개 이상**(안내서 필수). 근거 문서·위치·정답 핵심어를 함께 기록한다
  - 문서에 없는 질문 5개 이상(거절 = NO_EVIDENCE 기대)
  - 채점 기준을 사전에 정의한다: 정답 판정 규칙(핵심어 포함 또는 사람 판정), 근거 표시율, 근거 정확(정답 Chunk 포함 여부)
  - 평가용 문서는 CODE-008 샘플 문서를 쓴다. 샘플이 아직 없으면 QA가 평가용 가상 문서 초안을 `tests/qa/eval/docs/`에 직접 작성한다(실제 기관 자료·저작권 문서 금지)
- 측정 실행(T-Q05)은 모델이 확정(D-50)되고 기능 구현이 끝난 뒤에 한다. 측정 전에는 결과를 쓰지 않는다.

## [QA-001 회신] DOC-001~014 처리 내역 (MAIN, 2026-12-02) — QA는 반영 여부를 확인하고 DEFECTS 상태를 갱신한다
| DOC | 처리 | 반영 위치 |
|---|---|---|
| 001 | 수정안 채택: 양쪽 모든 공백·줄바꿈 제거 후 비교 | DECISIONS D-35, CLAUDE.md 6절, CODE_TASK CODE-002a |
| 002 | Question:Answer 1:1, 상태별 answer.text 저장값 정의 | D-36, puml(`Question *-- "1" Answer`), 04 문서. **03 docx ERD 그림·DB 표는 아직 미반영 → T-M18(03 v0.3)** |
| 003 | Category–Document를 단순 연관으로 변경, Document◇—Tag 근거를 관계별로 다시 씀 | puml, 04 문서 1절 |
| 004 | `SummaryService --> AiProvider` 연관으로 통일 | puml |
| 005 | MockAiProvider는 Adapter가 아닌 Target의 테스트 대역으로 분리해 기재 | 05 문서 3절 |
| 006 | OCP 효과 범위 정정(FileType·허용 확장자는 한 곳 수정) | 04 문서 3.2, 05 문서 1절 |
| 007 | 오류 코드 4종, 파싱·디코딩 실패를 "내용 검사"로 정의 | D-75 |
| 008 | 분류 삭제·이름 변경은 MVP 범위 외 → 관련 TC "해당 없음" | D-76 |
| 009 | QA 가정 채택(1부터, 제목 포함, 공백 줄은 빈 줄, PDF 페이지도 1부터) | D-77 |
| 010 | PromptBuilder 인젝션 대응 규칙 | D-78, CLAUDE.md 6절. 03 docx 9절 문장 추가는 T-M18 |
| 011 | `documind.ai.mock-scenario`로 TEST_PLAN 6절 시나리오 지원 | D-79, CODE_TASK |
| 012 | SCORING.md 2절 정의 채택, 근거 표시율 목표 100% | D-79a. 02 docx NFR-01 문장은 T-M18. **평가셋 기대 답변·Q17 포함 여부·채점 기준은 사용자 검토 대기** |
| 013 | 20MB 이하 허용, 질문 1,000자, page size 20/최대 100 | D-75, D-79b |
| 014 | 02·03 docx v0.2 반영 완료(question.document_id, 패턴 3종, 시퀀스 그림). v0.3에서 DOC-002·010·012 문장 반영 예정 | deliverables/02·03 v0.2 |

## [QA-004] CODE-002 골격 독립 검증 — 착수 가능 (파일 읽기·빌드는 가능, 커밋은 브랜치 구성 후)
- 대상: `backend/`, `frontend/`, CODE_REPORT [CODE-002]
- 점검 항목
  1. `./gradlew build`(H2)와 `npm run build`를 직접 실행한다.
  2. 패키지 구조가 D-11과 일치하는지 확인한다.
  3. 의존성 목록이 D-74 범위 안인지 확인한다(승인되지 않은 라이브러리 여부).
  4. 비밀정보 하드코딩 여부를 확인한다. application-local.yml은 열지 않는다.
  5. 엔티티와 ERD가 일치하는지 확인한다(DOC-002 1:1 반영 여부 포함).
  6. CODING_CONVENTION 위반 여부를 확인한다.
- 산출물: QA_REPORT [QA-004]. 코드 결함은 DEFECTS에 `DEF-xxx`로 등록한다.

## [QA-004 회신] (MAIN, 2026-12-02)
- DOC-005: CLAUDE.md 5절을 고쳤다(MockAiProvider는 테스트 대역). 03 docx 10절 문구는 T-M18(v0.3)에서 고친다.
- DOC-011: D-79에 partial-forged, summary-unknown-keyword를 추가했다. 프롬프트 기록(F03-03)은 JUnit으로만 판정한다.
- DEF-001: CODE에 전달했다. chore/project-init의 첫 커밋에 F-1과 회귀 테스트를 반드시 포함하라고 지시했다.
- DEF-002: D-89에 따라 MySQL `SHOW CREATE TABLE`로 수동 확인한다. 이 내용을 TC로 추가한다.
- MySQL 실행: D-90에 따라 bootRun은 허용한다. application-local.yml을 열거나 복사하는 것은 금지한다. 미실행 3항목은 이 방식으로 수행한다.
- cascade 관찰: D-91에 기록했다(삭제 기능을 구현할 때 반영).

## [평가셋 사전 대조 회신] (MAIN, 2026-12-03)
- 22/22 일치를 확인했고 PR #9를 병합했다.
- 결정 1 (Q22 '요금'이 인젝션 문서에서 검색되는 문제): 유지한다. CODE-005의 토큰화가 확정되면 다시 확인하고, 검증 장치(INVALID_EVIDENCE·NO_EVIDENCE)가 동작하는지 기록한다.
- 결정 2 (평가 DB 구성): D-95에 따라 평가 전용 DB `documind_eval`에 DOC-A~D만 넣고 측정한다.
  - DB 생성과 문서 적재 절차는 평가 시점에 MAIN이 준비한다.
  - 결과표에 문서 목록을 적는다.

## [QA-009] F-05 질의 이력 검증 — PR #11 (`feature/f05-query-history`, #10 위 스택, 지금은 develop 기준 diff)
- 점검 항목
  1. 단독 빌드
  2. `GET /api/questions` 목록: 최신순, 문서 필터, page/size 경계(최대 100, 이상값 400)
  3. `GET /api/questions/{id}`: 상세 형식이 POST 응답과 같은지, 없는 id는 404
  4. 상태 4종 이력이 모두 다시 보이는지(D-36)
  5. S-05 목록·상세, [다시 질문]으로 S-04에 질문과 범위가 넘어가는지
  6. 근거 문서 null-safe 처리(코드 리뷰)
- 실행 포트는 8080/5173(D-96)이다. 증거에 브랜치·커밋·포트를 기록한다.

## [QA-010] F-02 요약·키워드 검증 — PR #13 (`feature/f02-ai-summary` 등, #11 위 스택). QA-009 다음에 진행
- 점검 항목
  1. 단독 빌드
  2. 요약 생성·재생성(덮어쓰기)
  3. AI 실패 시 기존 요약을 유지하는지(D-41). Mock exception·timeout·broken-json으로 확인한다
  4. 키워드 원문 대조: `summary-unknown-keyword` 시나리오에서 "원문 미확인"이 표시되는지(D-42)
  5. "AI 생성"·Mock 배지와 모델명·생성 시각 표시
  6. **TC-F04-05(요약 키워드 검색, D-93) 재실행**
  7. 프롬프트 인젝션 문서(DOC-D) 요약에 지시문이 사실처럼 들어가는지: Mock이라 판정하지 않고 Ollama 평가 때 확인한다

## [QA-011] 샘플 문서·README 검증 — PR #16 (`feature/samples-readme`, CODE-008)
- 점검 항목
  1. `samples/`의 PDF 2개·TXT 3개를 업로드한다. 위치 표기와 오류가 없는지 확인한다.
  2. 가상 문서인지 검토한다. 실제 기관명·개인정보·저작권 문서가 없어야 한다(공고문 요건).
  3. `samples/README.md`의 질문 예시로 Mock 질의를 해 본다.
  4. 새 PC를 가정하고 README '실행 방법'을 처음부터 그대로 따라 한다. DB 준비, 실행, 포트, Mock 설정, 문제 해결 항목을 확인한다.
  5. `SampleDocumentsTest`를 실행한다.

## [QA-012] 검색 품질 개선·DEF-004 검증 — PR #17 (`feature/f03-search-quality`, CODE-005a, #13 위 스택)
- 결정 사항: D-31a ①~④(④는 '수량 표현'으로 좁힘), D-35, DEF-004
- 점검 항목
  1. 단독 빌드(테스트 125개)
  2. "연차는 며칠인가요?" → 15일 조항 Chunk가 1순위인지 API로 확인
  3. 의문사가 없는 질문은 순위가 이전과 같은지(회귀)
  4. 질문어만 있는 질문 → NO_EVIDENCE(AI 미호출)
  5. DEF-004 재검증: NBSP·전각 공백이 들어간 인용 → VERIFIED. 요약 키워드 대조도 같이 확인
  6. **평가셋 22문항의 정답 Chunk 상위 5위 포함률과 1순위 수를 다시 측정**해 이전(22/22, 1순위 19)과 비교한다. `search_replica.py`를 새 규칙으로 고치거나 API로 측정한다. 평가 전용 DB 조건(D-95)에서 측정한다.
  7. Q22(인젝션 문서 검색 여부)를 다시 확인한다.
- 병합 순서: #13 → #17. #16은 독립이다.

## [QA-011 회신] (MAIN, 2026-12-05)
- DOC-017은 제안 문구를 채택했다. CODE가 #16에 반영해 push하면 **문구 diff만 확인**하고 승인 여부를 회신한다.
- DEF-006은 D-99로 결정했다(검색 점수 계산 시에만 공백·줄바꿈 제거). CODE FIX-003 PR이 오면 QA-016으로 검증한다.
  - QA-016에는 평가셋 22문항 상위 5위·1순위 재측정과 README 예시 "화학물질이 피부에…"의 3쪽 인용 확인을 포함한다.
- README nit 4건은 모두 CODE에 전달했다. 상단 문구는 D-100에 따라 CODE가 삭제한다.
- CODE 데이터 문서 1·2의 제목 깨짐은 curl CP949로 생긴 테스트 데이터다(QA-005 기록). 시연 전 데이터 정리 때 함께 처리한다.

## [QA-017] FIX-005 검증 + NFR-01 2차 평가 (D-103) — 최우선
- PR 검증: 빌드, PromptBuilder 변경, Verifier 판정 규칙이 그대로인지(D-34·D-35, 코드 diff로 확인), chunkId 문자열 파싱, 거부 사유 로그 출력
- 2차 평가: 1차와 **같은 조건**으로 한다. 평가셋 QUESTIONS.md, 채점 SCORING.md(d6671d4), DB documind_eval, 모델 exaone3.5:2.4b, 29문항×3회, 가장 나쁜 회차 기준. 바뀌는 것은 FIX-005 빌드뿐이다.
  - 평가 전에 documind_eval의 question·answer 행을 지울지는 QA가 결정한다. 1차 이력을 보존하려면 행 id 구간만 기록하고 그대로 둬도 된다.
- 결과는 1차·2차 비교표로 낸다. 거부 사유 로그로 남은 INVALID 원인을 분석하고, 1차와 2차 값을 모두 보고한다.

## [QA-015] FIX-002 검증 — PR #28 (`fix/summary-concurrency-model`, develop 기준)
- DEF-005 재검증(D-98): 요약이 없는 문서에 동시 생성 요청(QA-010 재현 방법)을 보내 500이 0건이고 summary 행이 1개인지 확인한다. 409 `SUMMARY_IN_PROGRESS`가 나오면 메시지를 확인한다.
- D-97: 요약 패널에 "모델: mock"이 표시되는지 확인한다(스크린샷). 생성 시각은 범위 밖이다.
- 단독 빌드를 돌린다. 통과하면 DEF-005와 DOC-016을 Closed로 바꾼다.
- 참고: README 안내 문구는 #16에 들어갔다. QA-011에서 함께 확인한다.

## [QA-014] OllamaAdapter 선구현 검증 — PR #24 (`feature/ollama-integration`, CODE-009a)
- 점검 항목
  1. 단독 빌드를 돌리고, `MockRestServiceServer` 기반 테스트 목록을 리뷰한다(정상, 요청 형식, 500, 시간 초과, response 누락, Mock과 같은 계약).
  2. 기본 설정(provider=mock)에서 OllamaAdapter 빈이 생성되지 않는지 확인한다.
  3. provider=ollama인데 model이 비었을 때 기동 오류 메시지가 명확한지 확인한다.
  4. provider=ollama이고 서버가 없을 때(11434 미기동) 질문하면 **AI_ERROR로 이력이 저장되고 500이 나지 않는지** 확인한다. 실제 모델이 없어도 확인할 수 있는 항목이다.
  5. README 4절의 전환 방법을 확인한다.
- 실제 Ollama 응답 품질은 판정하지 않는다(사용자 연결 후 별도 진행).

## [QA-013] DEF-003 수정 재검증 — PR #20 (`fix/document-title-filename`, develop 기준)
- DEF-003 재현 파일명으로 확인한다: `../../evil`, `a\b\c.txt`, 확장자만 있는 이름, 공백만 있는 이름(→ "제목 없음").
- tagIds가 빠졌을 때와 null 요소가 있을 때 한국어 메시지가 나오는지 확인한다.
- 단독 빌드를 실행한다. 통과하면 DEF-003을 Closed로 바꾼다.
- 함께 할 것: CODE가 요청한 질문 40·41 본문의 DB 원본 HEX 조회(SELECT HEX(text) …)를 질문 1과 비교해 QA_REPORT에 적는다.

## [QA-008] F-03 문서 기반 Q&A·근거 검증 — CODE-005 PR이 올라오면 착수 (AI는 Mock 기준)
- 지금 할 일(PR 전): `tests/qa/eval/`의 기대 근거 위치를 실제 Chunk와 대조한다(SELECT만). 대상 문서는 DOC-A(id 4), DOC-C(3), DOC-B(20), DOC-D(21)다.
- PR 검증 항목
  1. 빌드와 단위 테스트를 실행한다. 특히 EvidenceVerifier의 **"7

일" 케이스(DOC-001, TC-F03-05)**를 확인한다.
  2. `documind.ai.mock-scenario` 10종별로 API를 호출해 상태와 저장 내용을 확인한다(D-79). 시나리오별 기대값:
     - normal → VERIFIED
     - not-answerable, empty-evidence → NO_EVIDENCE
     - forged-chunk-id, quote-not-in-source, partial-forged → INVALID_EVIDENCE
     - broken-json, exception, timeout → AI_ERROR
     - summary-unknown-keyword는 F-02에서 확인한다
  3. 검색 결과가 0건일 때 AI를 부르지 않는지(`lastPrompt` 또는 로그)와 NO_EVIDENCE로 저장되는지 확인한다.
  4. Question:Answer 1:1이 지켜지는지, 상태별 answer.text가 D-36대로 저장되는지 SELECT로 확인한다.
  5. 프롬프트에 인젝션 방지 문구가 있는지(D-78), 질문 1,000자 경계, 빈 질문 400, 없는 documentId 404를 확인한다.
  6. 화면 S-04에서 "AI 생성"·Mock·상태 배지와 근거 카드(문서명·p.N/문단 N·인용문)가 나오는지, 근거를 누르면 이동하는지 확인한다.
  7. 설계-구현 일치: Strategy(SearchStrategy)와 SRP 분리(PromptBuilder·EvidenceVerifier)가 ④⑤ 문서와 맞는지 본다.
- 실제 AI 정확도 측정(평가셋 실행)은 사용자가 Ollama를 연결한 뒤 별도 작업(QA-0xx)으로 한다. Mock 결과로 정확도를 기록하지 않는다.

## [QA-007] F-04 분류·태그·검색 검증 — PR #5 (`feature/f04-document-search`, #3 위 스택)
- 대상: CODE_REPORT [CODE-004], PR #5 브랜치
- 점검 항목
  1. 단독 빌드(테스트 55개)
  2. TC-F04 정상·예외: 중복 409(대소문자 무시), 없는 ID 404, 태그 전체 교체, 조건 AND 조합, 결과 없음, size 100 상한
  3. 검색어 특수문자 처리(`%`, `_`, `\`, `' OR 1=1`)와 한글 검색
  4. 요약 키워드 검색 경로(D-93): 요약이 없는 문서는 제목만 대상
  5. 분류 삭제·이름 변경 TC는 "해당 없음"(D-76)
  6. 화면 S-01 필터, S-06, S-03 메타 편집 렌더링
- 공유 MySQL에는 CODE가 만든 점검 데이터가 있다("[CODE] 점검분류", "[CODE] 점검태그", 문서 2의 메타 정보). QA 데이터에도 접두사를 붙여 서로 구분한다.
- QA_REPORT에 "PR #5 승인/보류"를 한 줄로 적는다.

## [QA-006] docx v0.3 재검토 — DOC-002·005·010·012
- 02·03 docx가 v0.3으로 개정됐다(MAIN, 2026-12-02).
  - 03: 그림 2 ERD를 다시 그렸다(Question–Answer 1:1, question.document_id). answer 행에 상태별 text 저장값을 넣었다. 9절에 인용문 공백 제거 비교와 프롬프트 인젝션 대응을, 10절에 MockAiProvider 역할을, 6절에 업로드 오류 코드를 반영했다.
  - 02: NFR-01 계산 방법과 근거 표시율 100%, NFR-03 검증 범위, F-01-01 오류 코드를 반영했다.
- 반영을 확인하면 DEFECTS를 갱신한다. 브랜치 `docs/project-design`의 PR(→develop)을 기준으로 본다.

## [QA-005] F-01 문서 업로드 검증 (CODE-003) — 착수 가능
- 대상: CODE_REPORT [CODE-003], 현재 작업 트리(공유 폴더). 아직 커밋되지 않았으므로 **작업 트리 기준**으로 판정하고, REPORT에 그 사실을 적는다.
- 점검 항목
  1. `./gradlew build`(테스트 38개) 직접 실행
  2. TC-F01 정상·예외 전체. `tests/qa/samples/invalid/` 8종 포함. 기대 HTTP는 D-75a(400/413/400/400)
  3. D-77 위치 표기: TXT 문단 1부터, PDF 페이지 1부터, 빈 페이지는 건너뛰되 번호 유지
  4. Factory Method 구조가 05 문서·puml과 일치하는지(설계-구현 일치)
  5. **NFR-02 성능 실측**: `tests/qa/samples/make_oversize.py` 등으로 5MB 이하 텍스트 기반 문서를 만들어 추출·저장 시간을 측정한다. TEST_PLAN 측정 절차를 따르고 반복 횟수·환경을 기록한다.
  6. DEF-002 MySQL 확인(D-89): `SHOW CREATE TABLE chunk`, `summary`, `answer`의 text 컬럼이 LONGTEXT인지
  7. 화면 S-02 업로드와 S-03 상세: 실제 렌더링 스크린샷 + 오류 메시지 표시
- 실행: bootRun(MySQL) 허용(D-90). 테스트로 만든 데이터는 문서 ID를 REPORT에 기록한다.
- 산출물: QA_REPORT [QA-005], TEST_CASES 실제 결과·판정 기입, 결함은 DEF-xxx

## [Git] 브랜치 규칙 도입 — `docs/management/GIT_CONVENTION.md` 필독
- QA 브랜치는 `test/test-cases`이고, 작업 폴더는 `C:\Users\dydql\Desktop\새 폴더\DocuMind-AI-qa`(예정)다.
- 구성이 끝났다는 MAIN의 통지 전까지 커밋·push·브랜치 전환은 금지다.

## 이후 예정 (CODE 진행에 맞춰 MAIN이 지시 추가)
- [QA-004] CODE-002 골격 검증(빌드, 패키지 구조, 의존성 목록, 비밀정보 하드코딩 여부)
- [QA-005~] 기능별 검증, 결함 재검증, 설계-구현 일치 리뷰, 코딩 규칙 준수 리뷰
