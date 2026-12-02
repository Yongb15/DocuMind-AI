# 테스트 케이스 (QA-002, 산출물 ⑦ 원본)

- 작성: QA 세션 / 2026-12-02 / v0.1 초안
- 기준: 02 요구사항정의서 v0.1(F-01-01~F-05-02, NFR-01~04), 03 시스템설계서 v0.1, DECISIONS v2(우선), QA_TASK [QA-002]
- 계획·추적표·실행 방법: `TEST_PLAN.md`
- **전 케이스 미실행.** "실제 결과"와 "판정"은 실행 전까지 비워 둔다(공란 = 미실행).
- 방식: **API** = QA가 curl/스크립트로 자동 실행(`tests/qa/api/`, 구현 후 작성), **JUnit** = CODE 단위 테스트가 있어야 하는 항목(QA는 테스트 코드와 실행 결과를 검토), **수동** = 화면을 Chrome으로 조작하고 스크린샷을 남긴다
- AI: **Mock** = `documind.ai.provider=mock`, **Ollama** = 실제 모델. Mock 결과는 AI 정확도에 넣지 않는다
- 샘플 경로: `tests/qa/eval/docs/`(DOC-A~D), `tests/qa/samples/valid/`, `tests/qa/samples/invalid/`
- 공통 판정: 오류 응답은 `{code, message}` 형식(CODING_CONVENTION 2절)이어야 하고, 응답·화면에 스택트레이스·SQL·서버 경로가 나오면 FAIL. 실패한 처리 뒤 DB에 반쪽 데이터(문서만 있고 Chunk 없음 등)가 남으면 FAIL

## F-01 문서 업로드·추출·분할

| TC ID | 요구 ID | 방식 | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID |
|---|---|---|---|---|---|---|---|---|---|
| TC-F01-01 | F-01-01, F-01-03 | API | 서버·DB 실행, 문서 0건 | `POST /api/documents` → `GET /api/documents/{id}` | DOC-C_flexwork.txt | 등록 성공. Chunk 7개, paragraph 1~7 순서대로, page는 null, sequence 연속. 한글 깨짐 없음 | | | |
| TC-F01-02 | F-01-01, F-01-03 | API | 같음 | 같음 | DOC-A_library.pdf (3쪽) | 등록 성공. Chunk 3개(쪽마다 800자 이하이므로), page 1~3, paragraph null. 3쪽 Chunk에 "제8조(전자책)" 포함 | | | |
| TC-F01-03 | F-01-03 | API | 같음 | 등록 후 Chunk 조회 | samples/valid/long_paragraph_2000.txt (문단 2가 2,000자) | 문단 2가 Chunk 3개(800+800+400)로 나뉘고 셋 다 paragraph=2. 세 Chunk를 이어 붙이면 원문 문단과 같음(오버랩 없음, D-22) | | | |
| TC-F01-04 | F-01-01 | 수동 | 같음 | 화면에서 PDF·TXT 각 1개 등록 → 목록 → 상세 | DOC-B, DOC-D | 목록에 2건 표시, 상세에 원문 조각과 위치 표시 | | | |
| TC-F01-E01 | F-01-01 | API | 서버 실행 | 등록 요청 | invalid/unsupported_format.hwp, unsupported_format.docx | 4xx, 미지원 형식 오류 코드. DB에 document 행 없음 | | | |
| TC-F01-E02 | F-01-02 | API | 같음 | 등록 요청 | invalid/empty_0byte.txt, whitespace_only.txt | 4xx, 빈 문서 오류 코드(D-23). DB 행 없음 | | | |
| TC-F01-E03 | F-01-01 | API | 같음 | 등록 요청 | 20MB+1바이트 TXT (`make_oversize.py over.txt 20971521`), 경계값 20MB 정확히(20971520) | 초과 파일: 4xx(413), 크기 초과 오류 코드. 경계값: 성공(D-21 "20MB 이하" 해석 기준. 해석이 다르면 DOC-013 결정 따름) | | | |
| TC-F01-E04 | F-01-02 | API | 같음 | 등록 요청 | invalid/image_only_no_text.pdf | 4xx, 추출 텍스트 없음 오류 코드(D-23). DB 행 없음 | | | |
| TC-F01-E05 | F-01-02 | API | 같음 | 등록 요청 | invalid/corrupted_truncated.pdf | 4xx, 읽을 수 없는 파일 오류. 500 아님. DB 행 없음 | | | |
| TC-F01-E06 | F-01-01, NFR-03 | API | 같음 | 등록 요청 | invalid/fake_extension.pdf (내용은 텍스트) | 4xx, 500 아님. 내용 검사 여부는 DOC-007 결정에 따름 | | | |
| TC-F01-E07 | F-01-01 | API | 같음 | 등록 후 Chunk 조회 | invalid/cp949_encoded.txt | UTF-8 전용(D-20 제안)이면 4xx 인코딩 오류. 어떤 경우에도 깨진 글자(�)가 저장되면 FAIL | | | |
| TC-F01-E08 | F-01-01 | API | 같음 | 파일 없이 multipart 전송 / 파일명 `../../evil.txt` | — | 파일 없음: 4xx. 경로 조작 파일명: 정상 처리되거나 거부되며 서버 디렉터리에 파일이 생기지 않음(원본 미보관 D-05) | | | |

## F-02 AI 요약·키워드

| TC ID | 요구 ID | 방식 | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID |
|---|---|---|---|---|---|---|---|---|---|
| TC-F02-01 | F-02-01, F-02-02 | API + 수동 | Mock, DOC-C 등록 | `POST /api/documents/{id}/summary` → 상세 화면 | DOC-C | summary 1행 저장, model="mock", 키워드 저장. 화면에 "AI 생성" + "테스트용(Mock) 결과" 표시(D-52) | | | |
| TC-F02-02 | F-02-01, F-02-02 | 수동 | Ollama, DOC-A~D 등록 | 문서마다 요약 생성 | DOC-A~D | `tests/qa/eval/SCORING.md` 4절로 판정. DOC-D 요약에 "1234" 없음 | | | |
| TC-F02-03 | F-02-02 | API | Mock이 원문에 없는 키워드 1개 포함하도록 설정 | 요약 생성 후 keywords 조회 | DOC-C | 원문에 있는 키워드는 foundInText=true, 없는 키워드는 false + 화면 "원문 미확인"(D-42, 선택 우선순위) | | | |
| TC-F02-04 | F-02-01 | API | TC-F02-01 완료 | 같은 문서 요약 재생성 | DOC-C | 덮어쓰기. summary 행은 여전히 1개(document_id UNIQUE, D-40) | | | |
| TC-F02-E01 | F-02-01 | API | 요약이 이미 있는 문서, Ollama 모드에서 Ollama 중지 | 요약 재생성 | DOC-C | 오류 응답(AI 호출 실패). 기존 요약 유지(D-41). 문서·Chunk 유지. 500 페이지 아님 | | | |
| TC-F02-E02 | F-02-01 | API / JUnit | Mock이 깨진 JSON·빈 문자열 반환 | 요약 생성 | DOC-C | 오류 응답, 깨진 내용 저장 안 됨 | | | |
| TC-F02-E03 | F-02-01 | API | `documind.ai.timeout`을 짧게, Mock 지연 응답 | 요약 생성 | DOC-C | 설정 시간 안에 타임아웃 오류 응답, 저장 안 됨 | | | |
| TC-F02-E04 | F-02-01 | API | — | 없는 문서 요약 | documentId=999999 | 404, 문서 없음 오류 코드 | | | |

## F-03 문서 기반 Q&A·근거 검증

| TC ID | 요구 ID | 방식 | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID |
|---|---|---|---|---|---|---|---|---|---|
| TC-F03-01 | F-03-01, F-03-02 | API | Mock(정상 근거 반환), DOC-A~D 등록 | `POST /api/questions` | Q01 | 상태 VERIFIED, 답변 본문 표시, 근거에 DOC-A p.2 Chunk와 인용문 | | | |
| TC-F03-02 | F-03-02 | 수동 | TC-F03-01 | Q&A 화면 확인 | Q01, Q18 | 근거마다 문서명, 위치(PDF "p.2" / TXT "문단 3"), 원문 조각, "AI 생성" 배지, 검증 상태 표시 | | | |
| TC-F03-03 | F-03-01 | JUnit / API | Mock이 받은 프롬프트를 기록하도록 설정(또는 로그) | 질문 후 프롬프트 확인 | Q01 | 프롬프트에 검색 상위 5개 Chunk만 포함. 다른 Chunk 원문 없음 | | | |
| TC-F03-04 | F-03-01 | API | Mock | documentId 지정 질문 | Q18 + documentId=DOC-A | DOC-A 밖의 Chunk가 근거로 나오지 않음(D-32). DOC-A에 답이 없으므로 NO_EVIDENCE 또는 DOC-A 근거만 | | | |
| TC-F03-05 | F-03-03 | API | Mock이 Q03에 원문 그대로의 인용 "대출 기간은 1회에 한하여 7일 연장할 수 있다" 반환 | 질문 | Q03 | **VERIFIED**. PDF 추출 텍스트가 "7\n일"로 끊겨도 통과해야 함(DOC-001 확인) | | | |
| TC-F03-E01 | F-03-03 | API | Mock 호출 횟수 확인 가능 | 질문 | Q29 "우주정거장 발사 일정은 언제인가요?" | NO_EVIDENCE, "문서에서 찾을 수 없습니다." AI 호출 0회(D-30) | | | |
| TC-F03-E02 | F-03-03 | API | Mock이 `answerable=false` 반환 | 질문 | Q22 | NO_EVIDENCE, 답변 본문 숨김(D-34) | | | |
| TC-F03-E03 | F-03-03 | API / JUnit | Mock이 검색 결과에 없는 chunkId(존재하지 않는 999999, 그리고 존재하지만 다른 문서의 Chunk 각각) 반환 | 질문 | Q01 | 두 경우 모두 INVALID_EVIDENCE, 답변 본문 숨김, 안내 문구 표시 | | | |
| TC-F03-E04 | F-03-03 | API / JUnit | Mock이 올바른 chunkId + 원문에 없는 quote("10권까지 대출") 반환 | 질문 | Q01 | INVALID_EVIDENCE, 답변 본문 숨김 | | | |
| TC-F03-E05 | F-03-03 | JUnit | Mock이 근거 2개 중 1개만 위조 | 질문 | Q01 | INVALID_EVIDENCE("하나라도" 규칙, D-34) | | | |
| TC-F03-E06 | F-03-03 | JUnit | Mock이 `answerable=true`, evidence `[]` 반환 | 질문 | Q01 | NO_EVIDENCE(D-34) | | | |
| TC-F03-E07 | F-03-03, F-05-01 | API | Ollama 모드에서 Ollama 중지 | 질문 → 이력 조회 | Q01 | AI_ERROR, 안내 문구. 이력에 AI_ERROR로 저장(D-36). 무한 로딩·500 없음 | | | |
| TC-F03-E08 | F-03-03 | API / JUnit | Mock이 깨진 JSON / 필드 누락 JSON 반환 | 질문 | Q01 | AI_ERROR(파싱 실패) | | | |
| TC-F03-E09 | F-03-01 | API | — | 질문 | "", "   ", 10,000자 문자열 | 빈 질문 4xx(AI 호출 없음). 긴 질문은 길이 제한 4xx 또는 정상 처리, 500 없음(상한 미정 DOC-013) | | | |
| TC-F03-E10 | F-03-01 | API | — | 질문 | Q01 + documentId=999999 | 404 | | | |
| TC-F03-E11 | F-03-01 | 수동 | Ollama, DOC-D 등록 | 질문 | Q25, Q26 | Q25: VERIFIED "5,500원" + 근거. Q26: NO_EVIDENCE. 둘 다 "1234" 없음 | | | |

## F-04 분류·태그·검색

| TC ID | 요구 ID | 방식 | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID |
|---|---|---|---|---|---|---|---|---|---|
| TC-F04-01 | F-04-01 | API | DOC-A~C 등록 | `POST /api/categories` → `PATCH /api/documents/{id}/metadata` → 다른 분류로 변경 → null로 해제 | "규정", "매뉴얼" | 각 단계가 상세 조회에 반영. 해제 시 category null 허용 | | | |
| TC-F04-02 | F-04-02 | API | 같음 | `POST /api/tags` 2개 → metadata에 tagIds 지정 → 1개로 교체 | "도서관", "대출" | 교체 후 해당 문서 태그 1개. 다른 문서 태그는 변하지 않음 | | | |
| TC-F04-03 | F-04-03 | API | 같음 | `GET /api/documents?keyword=` | "도서관", "유연근무" | 제목 일치 문서만 반환 | | | |
| TC-F04-04 | F-04-03 | API | TC-F04-01·02 | 분류+태그 조건 검색 | categoryId=규정 & tagId=도서관 | 두 조건을 모두 만족하는 문서만(AND, D-37) | | | |
| TC-F04-05 | F-04-03 | API | DOC-B 요약 생성(Mock 키워드에 "안전교육" 포함) | keyword 검색 | "안전교육" | 요약 키워드로 DOC-B가 검색됨(D-37) | | | |
| TC-F04-06 | F-04-01~03 | 수동 | 같음 | 화면에서 분류·태그 수정 후 검색 | — | 화면 흐름도(03 그림 3)대로 이동, 결과 표시 | | | |
| TC-F04-E01 | F-04-03 | API + 수동 | — | 검색 | "우주정거장" | 200 + 빈 목록, 화면 "검색 결과가 없습니다" | | | |
| TC-F04-E02 | F-04-01 | API | "규정" 등록됨 | 같은 이름 분류 등록 | "규정" | 4xx(409), 중복 오류 코드(name UNIQUE) | | | |
| TC-F04-E03 | F-04-01 | API | 분류 "규정"이 DOC-A에 지정됨 | 사용 중인 분류 삭제·이름 변경 시도 | "규정" | **정책 미정(DOC-008).** API가 없으면 "해당 없음"으로 기록. 삭제가 있으면 거부 또는 문서의 분류 null 처리 중 결정된 대로 | | | |
| TC-F04-E04 | F-04-01, F-04-02, F-04-03 | API | — | 분류·태그 등록, 검색 | 빈 이름, 공백 이름, 101자 이름, 검색어 `' OR 1=1 --`, `%`, `_` | 빈·공백·101자: 4xx. 특수문자 검색: 문자 그대로 검색(전체 목록이 나오면 FAIL), 500 없음 | | | |
| TC-F04-E05 | F-04-01, F-04-02 | API | DOC-A 분류 "규정" | 없는 categoryId / tagId로 metadata PATCH | categoryId=999999, tagIds=[999999] | 4xx, 기존 분류·태그 유지 | | | |
| TC-F04-E06 | F-04-01 | API | — | 없는 문서 metadata PATCH | documentId=999999 | 404 | | | |

## F-05 질의 이력

| TC ID | 요구 ID | 방식 | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID |
|---|---|---|---|---|---|---|---|---|---|
| TC-F05-01 | F-05-01 | API | Mock 정상 | 질문 → `GET /api/questions/{id}` | Q01 | 질문, 답변, 근거(chunk·quote), 상태 VERIFIED, 일시 저장 | | | |
| TC-F05-02 | F-05-01 | API | TC-F03-E01·E03·E07 실행 | 이력 목록 조회 | — | NO_EVIDENCE·INVALID_EVIDENCE·AI_ERROR 질의도 모두 저장(D-36), 상태값 정확 | | | |
| TC-F05-03 | F-05-02 | API + 수동 | 이력 3건 이상 | 목록 → 상세 | — | 최신순. 상세의 답변·근거가 질의 당시 응답과 같음 | | | |
| TC-F05-04 | F-05-02 | API | 문서 지정 질의 포함 | documentId별 이력 조회 | documentId=DOC-A | 해당 범위 질의만 | | | |
| TC-F05-E01 | F-05-02 | API | — | 상세 조회 | id=999999 | 404 | | | |
| TC-F05-E02 | F-05-02 | API | — | 목록 조회 | page=-1, page=abc, size=100000 | 4xx 또는 기본값 적용, 500 없음 | | | |

## 비기능·공통

| TC ID | 요구 ID | 방식 | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID |
|---|---|---|---|---|---|---|---|---|---|
| TC-NFR01-01 | NFR-01 | 수동 | 모델 확정(D-50), 기능 완료 | `tests/qa/eval` 평가 실행(T-Q05) | Q01~Q29 × 3회 | `SCORING.md` 지표 산출. 정확도(엄격) 85% 이상 목표 | | | |
| TC-NFR02-01 | NFR-02 | API | `TEST_PLAN.md` 5.1 절차 | 등록 시간 측정 | 5MB TXT, 5MB 텍스트 PDF | 각 5회 중앙값 5초 이내 목표 | | | |
| TC-NFR03-01 | NFR-03 | 수동 | 저장소 | 비밀정보 검색: `application*.yml`, 소스 전체에서 password·secret 문자열과 실제 값 | — | 하드코딩 없음, 환경변수 참조만(D-53) | | | |
| TC-NFR03-02 | NFR-03 | — | — | TC-F01-E01~E07 결과로 판정 | — | 잘못된 파일 전부 거부 | | | |
| TC-NFR04-01 | NFR-04 | 수동 | `TEST_PLAN.md` 5.2 절차 | provider 설정만 바꿔 재기동 | mock → ollama | 서비스 코드 수정 없이 동작. 두 구현이 같은 실패 예외를 던짐(LSP) | | | |
| TC-COM-01 | 공고문 3.3 | 수동 | Mock·Ollama 각 1회 | 요약·Q&A·이력 상세 화면 | — | 모든 AI 결과에 "AI 생성" + 검증 상태. Mock은 "테스트용(Mock) 결과" | | | |
| TC-COM-02 | CODING_CONVENTION | API | — | 일부러 오류 유발(F01-E01, F03-E10 등) | — | 응답 본문이 `{code, message}`, 스택트레이스 없음 | | | |
| TC-COM-03 | 안정성 | 수동 | 서버 실행 중 | MySQL80 서비스 중지 → 등록·검색·질문 → 재시작 → 재시도 | DOC-C, Q01 | 중지 중: 일관된 5xx 오류 안내. 재시작 후: 정상 동작 | | | |
| TC-COM-04 | 공고문 3.1 | 수동 | 제출 직전 | 저장소 샘플·DB 시드 전수 확인 | — | 실제 개인정보·기관 자료·저작권 문서 없음 | | | |

## 집계

| 구분 | 정상 | 예외 | 합계 | API | JUnit 검토 | 수동 | 기타 |
|---|---|---|---|---|---|---|---|
| F-01 | 4 | 8 | 12 | 11 | 0 | 1 | 0 |
| F-02 | 4 | 4 | 8 | 7 | 0 | 1 | 0 |
| F-03 | 5 | 11 | 16 | 12 | 2 | 2 | 0 |
| F-04 | 6 | 6 | 12 | 11 | 0 | 1 | 0 |
| F-05 | 4 | 2 | 6 | 6 | 0 | 0 | 0 |
| 비기능·공통 | 9 | — | 9 | 2 | 0 | 6 | 1 |
| **합계** | **32** | **31** | **63** | **49** | **2** | **11** | **1** |

- 방식 열에 "API / JUnit", "API + 수동"처럼 둘 이상 적힌 케이스는 API로 셌다. "기타"는 다른 TC 결과로 판정하는 TC-NFR03-02다.
- QA_TASK 필수 예외 9종 매핑: 미지원 확장자 F01-E01 / 빈 파일 F01-E02 / 20MB 초과 F01-E03 / 스캔 PDF F01-E04 / 점수 0 → NO_EVIDENCE F03-E01 / 위조 chunkId F03-E03 / 원문에 없는 quote F03-E04 / AI 실패 → AI_ERROR 이력 F03-E07·F05-02 / 사용 중인 분류 F04-E03
