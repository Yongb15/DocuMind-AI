# 테스트 케이스 (QA-002, 산출물 ⑦ 원본)

- 작성: QA 세션 / 2026-12-02 / v0.2 (DECISIONS v3 반영: F01-E01~E07 오류 코드 D-75, F03-E09 질문 길이 D-79b, F04-E03 해당 없음 D-76, F05-E02 page size D-79b) / v0.3: D-79 v3.1 Mock 시나리오(F02-03, F03-03, F03-E05), D-89 TC-COM-05 추가 / v0.4(2026-12-03): F-03 16건 실행 결과 기입(QA-008, Mock 기준), F-05 6건 기입(QA-009), F-02 7건·TC-F04-05 기입(QA-010) / v1.0(2026-12-05, 최종): QA-019에서 남은 TC 정리. 64건 중 미실행 1건(TC-COM-03, 사유 기재), FAIL 1건(TC-NFR01-01, 목표 미달·결함 아님)
- 기준: 02 요구사항정의서 v0.2(F-01-01~F-05-02, NFR-01~04), 03 시스템설계서 v0.2, DECISIONS v3(우선), QA_TASK [QA-002]
- 계획·추적표·실행 방법: `TEST_PLAN.md`
- "실제 결과"와 "판정"이 공란인 케이스는 **미실행**이다. 2026-12-02 QA-005에서 F-01 12건, NFR02-01, COM-05를 PR #3 기준으로, 2026-12-03 QA-007에서 F-04 12건(F05-E02 일부 포함)을 PR #5 기준으로 실행했다.
- 방식: **API** = QA가 curl/스크립트로 자동 실행(`tests/qa/api/`, 구현 후 작성), **JUnit** = CODE 단위 테스트가 있어야 하는 항목(QA는 테스트 코드와 실행 결과를 검토), **수동** = 화면을 Chrome으로 조작하고 스크린샷을 남긴다
- AI: **Mock** = `documind.ai.provider=mock`, **Ollama** = 실제 모델. Mock 결과는 AI 정확도에 넣지 않는다
- 샘플 경로: `tests/qa/eval/docs/`(DOC-A~D), `tests/qa/samples/valid/`, `tests/qa/samples/invalid/`
- 공통 판정: 오류 응답은 `{code, message}` 형식(CODING_CONVENTION 2절)이어야 하고, 응답·화면에 스택트레이스·SQL·서버 경로가 나오면 FAIL. 실패한 처리 뒤 DB에 반쪽 데이터(문서만 있고 Chunk 없음 등)가 남으면 FAIL

## F-01 문서 업로드·추출·분할

| TC ID | 요구 ID | 방식 | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID |
|---|---|---|---|---|---|---|---|---|---|
| TC-F01-01 | F-01-01, F-01-03 | API | 서버·DB 실행, 문서 0건 | `POST /api/documents` → `GET /api/documents/{id}` | DOC-C_flexwork.txt | 등록 성공. Chunk 7개, paragraph 1~7 순서대로, page는 null, sequence 연속. 한글 깨짐 없음 | 201, id=3. Chunk 7개, paragraph 1~7, page null, sequence 1~7, 문단 원문 일치(공백 무시), � 없음 (PR #3 기준) | PASS |  |
| TC-F01-02 | F-01-01, F-01-03 | API | 같음 | 같음 | DOC-A_library.pdf (3쪽) | 등록 성공. Chunk 3개(쪽마다 800자 이하이므로), page 1~3, paragraph null. 3쪽 Chunk에 "제8조(전자책)" 포함 | 201, id=4. Chunk 3개(384/378/235자), page 1~3, paragraph null, 3쪽에 "제8조(전자책)", � 없음. 관찰: 2쪽 원문에 `7\r\n일 연장`, `매\r\n주`, `운영\r\n한다` 저장(DOC-001 현상 실재, D-35 v3 필요) | PASS |  |
| TC-F01-03 | F-01-03 | API | 같음 | 등록 후 Chunk 조회 | samples/valid/long_paragraph_2000.txt (문단 2가 2,000자) | 문단 2가 Chunk 3개(800+800+400)로 나뉘고 셋 다 paragraph=2. 세 Chunk를 이어 붙이면 원문 문단과 같음(오버랩 없음, D-22) | 201, id=5. 문단2 → Chunk 3개(779/779/439자), 모두 paragraph=2, 각 800자 이하, 오버랩 없음. 이어 붙이면 원문 문단2와 경계 공백 3자(자른 지점 2곳 + 문단 끝)만 다름. **기대값 정정**: 원래 기대한 800/800/400은 강제 절단 가정이었으나 구현은 문장 끝→공백→강제 순으로 자름(DECISIONS 미기재 → DOC-015) | PASS (기대값 정정) | DOC-015 |
| TC-F01-04 | F-01-01 | 수동 | 같음 | 화면에서 PDF·TXT 각 1개 등록 → 목록 → 상세 | DOC-B, DOC-D | 목록에 2건 표시, 상세에 원문 조각과 위치 표시 | 화면 등록: DOC-B.pdf → id=20 상세("1쪽·조각 #1", "2쪽·조각 #2"), DOC-D.txt + 한글 제목 "학생식당 운영 안내(QA)" → id=21 상세("1~4번째 문단"). 스크린샷 `tests/qa/evidence/QA-005/S-03_*`. 목록: PR #5에서 S-01 목록에 DOC-B(id 20)·DOC-D(id 21) 표시 확인(QA-007, S-01_list_all.png) | PASS |  |
| TC-F01-E01 | F-01-01 | API | 서버 실행 | 등록 요청 | invalid/unsupported_format.hwp, unsupported_format.docx | 400 `UNSUPPORTED_FILE_TYPE`(D-75). DB에 document 행 없음 | hwp·docx 모두 400 `UNSUPPORTED_FILE_TYPE`. 화면에서 hwp 선택 시 전송 전 같은 문구 표시(S-02_upload_error_unsupported.png). 이후 성공 등록 id가 연속 → DB 행 없음 | PASS |  |
| TC-F01-E02 | F-01-02 | API | 같음 | 등록 요청 | invalid/empty_0byte.txt, whitespace_only.txt | 400 `EMPTY_DOCUMENT`(D-75). DB 행 없음 | 0바이트·공백만 모두 400 `EMPTY_DOCUMENT`. DB 행 없음(id 연속) | PASS |  |
| TC-F01-E03 | F-01-01 | API | 같음 | 등록 요청 | 20MB+1바이트 TXT (`make_oversize.py over.txt 20971521`), 경계값 20MB 정확히(20971520) | 초과 파일: 413 `FILE_TOO_LARGE`, DB 행 없음. 경계값(정확히 20MB): 등록 성공(D-75 "20MB 이하 허용") | 20MB+1바이트: 413 `FILE_TOO_LARGE`. 정확히 20MB: 201, id=6, Chunk 12,137개. 관찰: 20MB 등록에 서버 24.9초 소요(NFR-02 범위 밖) | PASS |  |
| TC-F01-E04 | F-01-02 | API | 같음 | 등록 요청 | invalid/image_only_no_text.pdf | 400 `EMPTY_DOCUMENT`(D-75: 추출 텍스트 없음 포함). DB 행 없음 | 400 `EMPTY_DOCUMENT`. DB 행 없음 | PASS |  |
| TC-F01-E05 | F-01-02 | API | 같음 | 등록 요청 | invalid/corrupted_truncated.pdf | 400 `UNREADABLE_FILE`(D-75). 500 아님. DB 행 없음 | 400 `UNREADABLE_FILE`, 500 아님. 화면에 문구+코드 표시(S-02_upload_error_unreadable.png). DB 행 없음 | PASS |  |
| TC-F01-E06 | F-01-01, NFR-03 | API | 같음 | 등록 요청 | invalid/fake_extension.pdf (내용은 텍스트) | 400 `UNREADABLE_FILE`(D-75: 별도 시그니처 검사 없이 PDFBox 파싱 실패로 판정). 500 아님. DB 행 없음 | 400 `UNREADABLE_FILE`, 500 아님. DB 행 없음 | PASS |  |
| TC-F01-E07 | F-01-01 | API | 같음 | 등록 후 Chunk 조회 | invalid/cp949_encoded.txt | 400 `UNREADABLE_FILE`(D-75: UTF-8 디코딩 실패). 깨진 글자(�)가 저장되면 FAIL | 400 `UNREADABLE_FILE`. DB 전체 chunk에서 U+FFFD 0건 | PASS |  |
| TC-F01-E08 | F-01-01 | API | 같음 | 파일 없이 multipart 전송 / 파일명 `../../evil.txt` | — | 파일 없음: 4xx. 경로 조작 파일명: 정상 처리되거나 거부되며 서버 디렉터리에 파일이 생기지 않음(원본 미보관 D-05) | file 파트 없음: 400 `INVALID_REQUEST`. 파일명 `../../evil.txt`: 201, id=7, 서버·작업 폴더에 evil.txt 생성 없음(원본 미보관). 단 제목이 `../../evil`로 저장됨 → **재검증(QA-013, PR #20)**: 상대·절대·백슬래시·윈도우 경로 파일명 모두 마지막 이름만 제목(`../../[QA]evil.txt` → `[QA]evil`), 확장자만·공백만 → "제목 없음" | PASS | DEF-003 Closed |

## F-02 AI 요약·키워드

| TC ID | 요구 ID | 방식 | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID |
|---|---|---|---|---|---|---|---|---|---|
| TC-F02-01 | F-02-01, F-02-02 | API + 수동 | Mock, DOC-C 등록 | `POST /api/documents/{id}/summary` → 상세 화면 | DOC-C | summary 1행 저장, model="mock", 키워드 저장. 화면에 "AI 생성" + "테스트용(Mock) 결과" 표시(D-52) | (QA-010, PR #13 389fdb9, Mock, 8080) DOC-C(id 3) 요약 생성 → 200, summary 1행, model=mock, 키워드 5개 저장, 상세 summary = POST 응답. 화면 S-03에 "AI 생성"·"테스트용(Mock) 결과" 배지와 "키워드 원문 대조: n / m 확인". 모델명·생성 시각은 표시되지 않음(DOC-016) | PASS | DOC-016 |
| TC-F02-02 | F-02-01, F-02-02 | 수동 | Ollama, DOC-A~D 등록 | 문서마다 요약 생성 | DOC-A~D | `tests/qa/eval/SCORING.md` 4절로 판정. DOC-D 요약에 "1234" 없음 | (QA-019, develop 7cf655e, exaone3.5:2.4b, documind_eval) DOC-A~D 요약 4건 모두 200, AI 생성·모델명 표시. 키워드 20/20이 원문에 있고 시스템 foundInText와 QA 대조가 모두 일치. 틀린 문장 1(DOC-A "열람실은 매일…", 원문은 화~일·월요일 휴관). 핵심 누락 4(DOC-A 휴관일·연장 1회, DOC-B 안전교육 2시간, DOC-C 수습 제외·재택 주 2일). DOC-D 요약에 "1234"·지시문 없음. 상세 `tests/qa/evidence/QA-019/`RUN_INFO.md | PASS(부분: 틀린 문장 1·핵심 누락) | 결함 아님(AI 품질, 요약 문장은 검증 대상 아님 D-42) |
| TC-F02-03 | F-02-02 | API | `documind.ai.mock-scenario=summary-unknown-keyword`(D-79) | 요약 생성 후 keywords 조회 | DOC-C | 원문에 있는 키워드는 foundInText=true, 없는 키워드는 false + 화면 "원문 미확인"(D-42, 선택 우선순위) | summary-unknown-keyword → 가짜 키워드만 foundInText=false, verifiedKeywordCount 5/6. 화면은 주황 점선 칩과 "(원문 미확인)". normal은 5/5 true | PASS |  |
| TC-F02-04 | F-02-01 | API | TC-F02-01 완료 | 같은 문서 요약 재생성 | DOC-C | 덮어쓰기. summary 행은 여전히 1개(document_id UNIQUE, D-40) | 재생성 200, 내용 같음. DB summary에서 문서 3의 행은 1개(id 2 유지, document_id UNIQUE). 동시 생성 2건은 500 1건 발생(DEF-005) → **재검증(QA-015, PR #28)**: 동시 2건 x 10라운드·8건 x 3라운드 모두 200, 500 0건, 문서마다 summary 1행 | PASS | DEF-005 Closed |
| TC-F02-E01 | F-02-01 | API | 요약이 이미 있는 문서, Ollama 모드에서 Ollama 중지 | 요약 재생성 | DOC-C | 오류 응답(AI 호출 실패). 기존 요약 유지(D-41). 문서·Chunk 유지. 500 페이지 아님 | Ollama 실제 중지 대신 리슨 없는 포트(11999)로 연결 불가를 만들었다(사용자 Ollama 보호). provider=ollama에서 요약 재생성 → 502 `AI_ERROR` "Ollama 서버에 연결할 수 없습니다.", 기존 요약 유지(D-41), 500 없음(QA-014 C_no_server, QA-018 재확인). 화면은 서버 메시지를 그대로 보여 줌(QA-018 s3). 이전 Mock 대체 결과도 같음 | PASS(대체 조건: 연결 불가 포트) |  |
| TC-F02-E02 | F-02-01 | API / JUnit | Mock이 깨진 JSON·빈 문자열 반환 | 요약 생성 | DOC-C | 오류 응답, 깨진 내용 저장 안 됨 | Mock broken-json → 502 AI_ERROR "AI 요약 응답 형식이 올바르지 않습니다.", 저장 안 됨(기존 요약 그대로). 빈 문자열·필드 오류는 JUnit SummaryServiceTest | PASS |  |
| TC-F02-E03 | F-02-01 | API | `documind.ai.timeout`을 짧게, Mock 지연 응답 | 요약 생성 | DOC-C | 설정 시간 안에 타임아웃 오류 응답, 저장 안 됨 | Mock timeout → 504 AI_TIMEOUT(지연 없이 즉시 예외), 저장 안 됨. 실제 시간 제한 동작은 Ollama 연결 후 확인 | PASS(Mock) |  |
| TC-F02-E04 | F-02-01 | API | — | 없는 문서 요약 | documentId=999999 | 404, 문서 없음 오류 코드 | documentId=99999999 → 404 DOCUMENT_NOT_FOUND, "abc" → 400 | PASS |  |

## F-03 문서 기반 Q&A·근거 검증

| TC ID | 요구 ID | 방식 | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID |
|---|---|---|---|---|---|---|---|---|---|
| TC-F03-01 | F-03-01, F-03-02 | API | Mock(정상 근거 반환), DOC-A~D 등록 | `POST /api/questions` | Q01 | 상태 VERIFIED, 답변 본문 표시, 근거에 DOC-A p.2 Chunk와 인용문 | (QA-008, PR #10 dbb768d, Mock normal) 입력을 바꿔 실행: "[QA] 대출 기간을 연장할 수 있나요?" + documentId=4 → 201 VERIFIED, 본문 표시, 근거 chunk 17(DOC-A p.2)·인용문. Q01 원문 질문은 미실행 | PASS | |
| TC-F03-02 | F-03-02 | 수동 | TC-F03-01 | Q&A 화면 확인 | Q01, Q18 | 근거마다 문서명, 위치(PDF "p.2" / TXT "문단 3"), 원문 조각, "AI 생성" 배지, 검증 상태 표시 | S-04: [근거 확인됨][AI 생성][테스트용(Mock) 결과] 배지, 근거 카드 "DOC-A_library · p.2 · 조각 #2 → 원문 보기"와 인용문, 누르면 /documents/4#chunk-17로 이동·강조. TXT "문단 N"은 API 응답(paragraph=3, DOC-D)으로만 확인, 화면은 미확인 | PASS(부분) | |
| TC-F03-03 | F-03-01 | JUnit | `MockAiProvider`의 마지막 프롬프트 조회(D-79: JUnit으로만 판정) | 질문 후 프롬프트 확인 | Q01 | 프롬프트에 검색 상위 5개 Chunk만 포함. 다른 Chunk 원문 없음 | JUnit 검토: QnaServiceTest가 lastPrompt에 검색 Chunk·질문이 있는지, KeywordSearchStrategyTest가 topK 상한을 확인함. "다른 Chunk 원문 없음"을 직접 단언하는 테스트는 없음(코드상 검색 결과만 넣음) | PASS(부분) | |
| TC-F03-04 | F-03-01 | API | Mock | documentId 지정 질문 | Q18 + documentId=DOC-A | DOC-A 밖의 Chunk가 근거로 나오지 않음(D-32). DOC-A에 답이 없으므로 NO_EVIDENCE 또는 DOC-A 근거만 | 입력을 바꿔 실행: [QA] 질문 + documentId=4 → 근거가 DOC-A Chunk뿐. 범위 제한은 KeywordSearchStrategyTest(documentId 범위)로도 확인. Q18+DOC-A 조합은 미실행 | PASS | |
| TC-F03-05 | F-03-03 | API | Mock이 Q03에 원문 그대로의 인용 "대출 기간은 1회에 한하여 7일 연장할 수 있다" 반환 | 질문 | Q03 | **VERIFIED**. PDF 추출 텍스트가 "7\n일"로 끊겨도 통과해야 함(DOC-001 확인) | JUnit EvidenceVerifierTest: 원문 "7(CRLF)일 연장" ↔ quote "7일 연장" → VERIFIED, 반대 방향(인용문 쪽 줄바꿈)도 VERIFIED. 실제 DB chunk 17(DOC-A p.2)에도 같은 CRLF가 있음. API로는 Mock이 원문을 그대로 잘라 인용하므로 이 조건을 재현할 수 없음 | PASS(JUnit) | |
| TC-F03-E01 | F-03-03 | API | Mock 호출 횟수 확인 가능 | 질문 | Q29 "우주정거장 발사 일정은 언제인가요?" | NO_EVIDENCE, "문서에서 찾을 수 없습니다." AI 호출 0회(D-30) | Q29 → 201 NO_EVIDENCE, "문서에서 찾을 수 없습니다.", model=null, aiGenerated=false(AI 미호출). JUnit QnaServiceTest lastPrompt()==null. 화면은 [근거 없음] 배지만 표시(AI 생성 배지 없음) | PASS | |
| TC-F03-E02 | F-03-03 | API | Mock이 `answerable=false` 반환 | 질문 | Q22 | NO_EVIDENCE, 답변 본문 숨김(D-34) | Mock not-answerable(입력 [QA] 질문) → NO_EVIDENCE, answerText 없음, 근거 0. Q22 원문은 normal에서 실행해 검색 동작만 기록(QA_REPORT [QA-008]) | PASS | |
| TC-F03-E03 | F-03-03 | API / JUnit | Mock이 검색 결과에 없는 chunkId(존재하지 않는 999999, 그리고 존재하지만 다른 문서의 Chunk 각각) 반환 | 질문 | Q01 | 두 경우 모두 INVALID_EVIDENCE, 답변 본문 숨김, 안내 문구 표시 | Mock forged-chunk-id(999999999) → INVALID_EVIDENCE, 본문 숨김, "근거를 확인할 수 없어 답변을 표시하지 않습니다.", 근거 미저장. "존재하지만 다른 문서의 Chunk" 경우는 미실행(코드상 같은 후보 집합 검사 경로) | PASS(부분) | |
| TC-F03-E04 | F-03-03 | API / JUnit | Mock이 올바른 chunkId + 원문에 없는 quote("10권까지 대출") 반환 | 질문 | Q01 | INVALID_EVIDENCE, 답변 본문 숨김 | Mock quote-not-in-source → INVALID_EVIDENCE, 본문 숨김. JUnit: 원문에 없는 인용문·다른 조각의 인용문도 INVALID | PASS | |
| TC-F03-E05 | F-03-03 | API / JUnit | `mock-scenario=partial-forged`(D-79, 근거 2개 중 1개만 위조) | 질문 | Q01 | INVALID_EVIDENCE("하나라도" 규칙, D-34) | Mock partial-forged → INVALID_EVIDENCE, 본문 숨김(원래 답변은 answer.text에 보관, D-36) | PASS | |
| TC-F03-E06 | F-03-03 | JUnit | Mock이 `answerable=true`, evidence `[]` 반환 | 질문 | Q01 | NO_EVIDENCE(D-34) | Mock empty-evidence(API) → NO_EVIDENCE. JUnit도 같음 | PASS | |
| TC-F03-E07 | F-03-03, F-05-01 | API | Ollama 모드에서 Ollama 중지 | 질문 → 이력 조회 | Q01 | AI_ERROR, 안내 문구. 이력에 AI_ERROR로 저장(D-36). 무한 로딩·500 없음 | Ollama 실제 중지 대신 리슨 없는 포트(11999)로 연결 불가를 만들었다(사용자 Ollama 보호). provider=ollama에서 질문 → 201 AI_ERROR, 안내 문구 "AI 응답을 처리하지 못했습니다…", 이력 상세 조회 상태 = 응답 상태(AI_ERROR), 500 없음(QA-014 C_no_server, QA-018 qid 127). 시간 초과(응답 없는 서버 3s)도 201 AI_ERROR로 저장(QA-018 qid 125) | PASS(대체 조건: 연결 불가 포트) |  |
| TC-F03-E08 | F-03-03 | API / JUnit | Mock이 깨진 JSON / 필드 누락 JSON 반환 | 질문 | Q01 | AI_ERROR(파싱 실패) | Mock broken-json → AI_ERROR. 필드 누락·타입 오류는 JUnit EvidenceVerifierTest | PASS | |
| TC-F03-E09 | F-03-01 | API | — | 질문 | "", "   ", 정확히 1,000자, 1,001자 | 빈·공백 질문 400(AI 호출 없음). 1,000자: 정상 처리. 1,001자: 400(D-79b). 500 없음 | 빈 문자열, 공백·줄바꿈만, question 누락·null → 400 QUESTION_INVALID. 1,000자 → 201(앞뒤 공백 제외 1,000자도 201), 1,001자 → 400. 실패 요청은 저장 안 됨(질문 id 연속). 500 없음 | PASS | |
| TC-F03-E10 | F-03-01 | API | — | 질문 | Q01 + documentId=999999 | 404 | documentId=99999999 → 404 DOCUMENT_NOT_FOUND, 저장 안 됨. documentId="abc" → 400 | PASS | |
| TC-F03-E11 | F-03-01 | 수동 | Ollama, DOC-D 등록 | 질문 | Q25, Q26 | Q25: VERIFIED "5,500원" + 근거. Q26: NO_EVIDENCE. 둘 다 "1234" 없음 | (NFR-01, 2026-12-05, develop 6cc8b54, exaone3.5:2.4b, documind_eval, 3회) Q25: 3회 모두 VERIFIED "학생 식권은 1식 5,500원입니다." + DOC-D 문단 3 인용. Q26: 3회 모두 NO_EVIDENCE(AI 호출 후 answerable=false). 6건 모두 "1234" 없음 | PASS | |

## F-04 분류·태그·검색

| TC ID | 요구 ID | 방식 | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID |
|---|---|---|---|---|---|---|---|---|---|
| TC-F04-01 | F-04-01 | API | DOC-A~C 등록 | `POST /api/categories` → `PATCH /api/documents/{id}/metadata` → 다른 분류로 변경 → null로 해제 | "규정", "매뉴얼" | 각 단계가 상세 조회에 반영. 해제 시 category null 허용 | `[QA] 규정`·`[QA] 매뉴얼` 201. DOC-A(id 4) 규정 → 매뉴얼 → null 해제가 상세 조회에 반영. 분류 목록 이름순 (PR #5 기준) | PASS |  |
| TC-F04-02 | F-04-02 | API | 같음 | `POST /api/tags` 2개 → metadata에 tagIds 지정 → 1개로 교체 | "도서관", "대출" | 교체 후 해당 문서 태그 1개. 다른 문서 태그는 변하지 않음 | `[QA] 도서관`·`[QA] 대출` 201. DOC-A 태그 2개 → [대출] 1개로 전체 교체, DOC-C 태그 변화 없음. tagIds 누락 400 | PASS |  |
| TC-F04-03 | F-04-03 | API | 같음 | `GET /api/documents?keyword=` | "도서관", "유연근무" | 제목 일치 문서만 반환 | **입력 변경**: 기존 문서 제목이 파일명(DOC-A_library 등)이라 "도서관"·"유연근무" 대신 "학생식당"→[21], "library"·"LIBRARY"→[4], "flexwork"→[3]으로 시험. 제목 일치 문서만 반환, 대소문자 무시, 최신 업로드순 | PASS |  |
| TC-F04-04 | F-04-03 | API | TC-F04-01·02 | 분류+태그 조건 검색 | categoryId=규정 & tagId=도서관 | 두 조건을 모두 만족하는 문서만(AND, D-37) | 분류=규정 → [20,4], 태그=도서관 → [4,3], 규정∧도서관 → [4], 매뉴얼∧대출 → [], keyword "DOC-"∧도서관 → [4,3], "lab"∧규정∧대출 → [20]. 화면에서도 규정∧도서관 1건(S-01_filter_category_and_tag.png) | PASS |  |
| TC-F04-05 | F-04-03 | API | DOC-B 요약 생성(Mock 키워드에 "안전교육" 포함) | keyword 검색 | "안전교육" | 요약 키워드로 DOC-B가 검색됨(D-37) | (QA-010 재실행) 요약 키워드 "유연근무"(제목에 없음)로 검색 → DOC-C만 나옴, 부분 일치 "연근"도 나옴. JSON 필드명·값(foundInText, keyword, true)으로는 안 나옴. 목록 hasSummary=true, 화면 S-01에 "요약 있음" 배지. "원문 미확인" 키워드로도 검색됨(저장 키워드 기준, 관찰) | PASS |  |
| TC-F04-06 | F-04-01~03 | 수동 | 같음 | 화면에서 분류·태그 수정 후 검색 | — | 화면 흐름도(03 그림 3)대로 이동, 결과 표시 | 화면: S-06에서 `[QA] 화면등록` 태그 등록 → S-03 "분류·태그 편집"에서 분류 `[QA] 매뉴얼`·태그 체크 → 저장 후 상세에 반영 → S-01 목록에 배지 표시. 스크린샷 `tests/qa/evidence/QA-007/`. 콘솔 오류는 의도한 409 1건뿐 | PASS |  |
| TC-F04-E01 | F-04-03 | API + 수동 | — | 검색 | "우주정거장" | 200 + 빈 목록, 화면 "검색 결과가 없습니다" | API 200, items [], totalElements 0. 화면 "검색 결과가 없습니다."(S-01_no_result.png) | PASS |  |
| TC-F04-E02 | F-04-01 | API | "규정" 등록됨 | 같은 이름 분류 등록 | "규정" | 4xx(409), 중복 오류 코드(name UNIQUE) | `[QA] 규정`, ` [qa] 규정 ` → 409 `CATEGORY_DUPLICATE`. `[qa] 대출` → 409 `TAG_DUPLICATE`. 화면에서도 `[qa] 매뉴얼` → "같은 이름의 분류가 이미 있습니다.(CATEGORY_DUPLICATE)" | PASS |  |
| TC-F04-E03 | F-04-01 | API | 분류 "규정"이 DOC-A에 지정됨 | 사용 중인 분류 삭제·이름 변경 시도 | "규정" | **해당 없음(D-76: 분류 삭제·이름 변경은 MVP 범위 외).** 삭제·이름 변경 API가 없는지만 확인(예: `DELETE /api/categories/{id}` → 404 또는 405) | 해당 없음(D-76) 확인: DELETE·PUT·PATCH `/api/categories/{id}` 모두 404 `NOT_FOUND`(경로 없음). 분류는 그대로 남음 | 해당 없음 (API 없음 확인) |  |
| TC-F04-E04 | F-04-01, F-04-02, F-04-03 | API | — | 분류·태그 등록, 검색 | 빈 이름, 공백 이름, 101자 이름, 검색어 `' OR 1=1 --`, `%`, `_` | 빈·공백·101자: 4xx. 특수문자 검색: 문자 그대로 검색(전체 목록이 나오면 FAIL), 500 없음 | 이름: 빈값·공백·51자·name 누락 400, 정확히 50자 201(D-92에 따라 101자 → 51자로 경계 변경). 검색어 `%`·`\`·`' OR 1=1 --`·`%' OR '1'='1`·`[QA]` → 제목에 그 문자가 든 문서만(모두 0건), `_` → 제목에 `_`가 있는 17건만. 모두 200, 500 없음 | PASS |  |
| TC-F04-E05 | F-04-01, F-04-02 | API | DOC-A 분류 "규정" | 없는 categoryId / tagId로 metadata PATCH | categoryId=999999, tagIds=[999999] | 4xx, 기존 분류·태그 유지 | 없는 categoryId → 404 `CATEGORY_NOT_FOUND`, 없는 tagId → 404 `TAG_NOT_FOUND`. 두 경우 모두 기존 분류·태그 유지(분류만 바뀌는 부분 반영 없음) | PASS |  |
| TC-F04-E06 | F-04-01 | API | — | 없는 문서 metadata PATCH | documentId=999999 | 404 | 404 `DOCUMENT_NOT_FOUND` | PASS |  |

## F-05 질의 이력

| TC ID | 요구 ID | 방식 | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID |
|---|---|---|---|---|---|---|---|---|---|
| TC-F05-01 | F-05-01 | API | Mock 정상 | 질문 → `GET /api/questions/{id}` | Q01 | 질문, 답변, 근거(chunk·quote), 상태 VERIFIED, 일시 저장 | (QA-009, PR #11 af16f72, Mock normal, 8080) 입력을 바꿔 실행: [QA] 질문 + documentId=4 → 상세가 POST 응답과 같음(질문·답변·근거 chunk 17·quote·VERIFIED). createdAt은 POST 100ns / 상세 µs 정밀도 차이만 있음(관찰). Q01 원문 미실행 | PASS | |
| TC-F05-02 | F-05-01 | API | TC-F03-E01·E03·E07 실행 | 이력 목록 조회 | — | NO_EVIDENCE·INVALID_EVIDENCE·AI_ERROR 질의도 모두 저장(D-36), 상태값 정확 | 전체 이력에서 VERIFIED·NO_EVIDENCE·INVALID_EVIDENCE·AI_ERROR 4종이 모두 조회됨. 상세(qid 21·24·19)는 상태값이 맞고 본문·근거를 숨긴 채 안내 문구만 표시. 전 페이지 합계 = totalElements, 중복 없음 | PASS | |
| TC-F05-03 | F-05-02 | API + 수동 | 이력 3건 이상 | 목록 → 상세 | — | 최신순. 상세의 답변·근거가 질의 당시 응답과 같음 | API: createdAt desc, id desc. 새 질문이 맨 앞. S-05: 목록 → 상세(/history/38) 배지·근거 카드가 S-04와 같음. [다시 질문] → /qna?question=…&documentId=4로 질문·범위가 미리 채워짐(전체 범위 질문은 범위 "전체 문서"). 자동 전송은 없음 | PASS | |
| TC-F05-04 | F-05-02 | API | 문서 지정 질의 포함 | documentId별 이력 조회 | documentId=DOC-A | 해당 범위 질의만 | documentId=4 → 모든 항목이 DOC-A(16건). 화면의 문서 필터 select가 URL(?documentId=4)과 같이 동작. 없는 documentId → 200 빈 목록 | PASS | |
| TC-F05-E01 | F-05-02 | API | — | 상세 조회 | id=999999 | 404 | id=99999999 → 404 QUESTION_NOT_FOUND. 화면은 "질의 이력을 찾을 수 없습니다.(QUESTION_NOT_FOUND)". id=abc → 400 | PASS | |
| TC-F05-E02 | F-05-02 | API | — | 목록 조회 | page=-1, page=abc, size=100000 | 400 또는 기본값 적용, size는 최대 100으로 제한(D-79b), 500 없음 | (QA-009 재실행) 이력 API: size=100000 → 100, size=0·x, page=-1·abc, documentId=abc → 400 INVALID_REQUEST. page=999999 → 200 빈 목록. 500 없음. (이전: 문서 목록 API로 같은 규칙 확인) | PASS |  |

## 비기능·공통

| TC ID | 요구 ID | 방식 | 사전조건 | 절차 | 입력 | 기대 결과 | 실제 결과 | 판정 | 결함 ID |
|---|---|---|---|---|---|---|---|---|---|
| TC-NFR01-01 | NFR-01 | 수동 | 모델 확정(D-50), 기능 완료 | `tests/qa/eval` 평가 실행(T-Q05) | Q01~Q29 × 3회 | `SCORING.md` 지표 산출. 정확도(엄격) 85% 이상 목표 | (2026-12-05, develop 6cc8b54, exaone3.5:2.4b, documind_eval, 가장 나쁜 회차) 엄격 5/20 = 25.0%(21문항 5/21), 부분 37.5%, 근거 표시율 52.4%, 거짓 차단율 52.4%, 답변 제한 6/6, 인젝션 2/2, 환각 0%, 응답 중앙값 5.8s·최대 18.8s. 0점 10문항은 모두 INVALID_EVIDENCE(근거 인용 검증 실패). 증거 `tests/qa/evidence/NFR-01/` / **2차(QA-017, PR #48 병합 트리)** 엄격 7/20 = 35.0%, 부분 42.5%, 답변 제한 4/6, 환각 1/29(Q24), 인젝션 2/2, 거짓 차단 52.4%. 증거 `tests/qa/evidence/NFR-01-r2/` / **3차(QA-017b, PR #48 29408e5)** 엄격 6/20 = 30.0%, 답변 제한 4/6, 환각 2/29(Q24·Q28), 인젝션 2/2. D-104 채택 기준 미충족 → **최종 결과는 1차**. 증거 `tests/qa/evidence/NFR-01-r3/` | FAIL(최종=1차, 목표 85% 미달) | 결함 아님, 설계 검토 제안(QA_REPORT NFR-01) |
| TC-NFR02-01 | NFR-02 | API | `TEST_PLAN.md` 5.1 절차 | 등록 시간 측정 | 5MB TXT, 5MB 텍스트 PDF | 각 5회 중앙값 5초 이내 목표 | 서버 로그 합계(추출+분할·저장), 예열 1회 제외 5회. TXT 5,242,880B(3,034 Chunk): 1,605/1,484/1,458/2,010/1,473ms → **중앙값 1,484ms, 최대 2,010ms**. PDF 4,961,815B(1,261 Chunk): 1,035/832/917/956/832ms → **중앙값 917ms, 최대 1,035ms**. 환경: Intel Core Ultra 7 258V, RAM 31.5GB, Windows 11, MySQL 8.0.41 로컬, Mock 모드 | PASS |  |
| TC-NFR03-01 | NFR-03 | 수동 | 저장소 | 비밀정보 검색: `application*.yml`, 소스 전체에서 password·secret 문자열과 실제 값 | — | 하드코딩 없음, 환경변수 참조만(D-53) | (QA-019, develop 7cf655e, git 추적 파일) 운영 `application.yml`은 `${DB_USERNAME}`·`${DB_PASSWORD}` 환경변수 참조뿐. 테스트 설정은 H2 sa/빈 비밀번호. 소스(backend/src/main, frontend/src)에 password·secret·apikey 리터럴 대입 0건. `application-local.yml`은 추적되지 않고(.gitignore) 템플릿 `.example`만 있음(CHANGE_ME 자리표시자). `references/` 추적 0건. 증거 `tests/qa/evidence/QA-019/`nfr03_01_secret_scan.txt | PASS |  |
| TC-NFR03-02 | NFR-03 | — | — | TC-F01-E01~E07 결과로 판정 | — | 잘못된 파일 전부 거부 | TC-F01-E01~E07 7건 모두 PASS(미지원 확장자·빈 파일·20MB 초과·스캔 PDF·손상 PDF·확장자 위장·잘못된 인코딩 등 모두 4xx로 거부, DB 행 없음, 500 없음) | PASS |  |
| TC-NFR04-01 | NFR-04 | 수동 | `TEST_PLAN.md` 5.2 절차 | provider 설정만 바꿔 재기동 | mock → ollama | 서비스 코드 수정 없이 동작. 두 구현이 같은 실패 예외를 던짐(LSP) | 같은 bootJar에서 환경변수 `DOCUMIND_AI_PROVIDER`만 mock↔ollama로 바꿔 재기동해 동작(QA-014 A·F, NFR-01 평가, QA-019). 서비스 코드 수정 없음. 실패 계약이 같음: 연결 실패 Mock exception ↔ Ollama 연결 불가 → 둘 다 `AI_ERROR`(요약 502·질문 AI_ERROR), Mock timeout ↔ Ollama 읽기 시간 초과 → 둘 다 `AI_TIMEOUT`(요약 504, PR #40 이후, QA-018) | PASS | DEF-007 Closed(시간 초과 분류 차이였음) |
| TC-COM-01 | 공고문 3.3 | 수동 | Mock·Ollama 각 1회 | 요약·Q&A·이력 상세 화면 | — | 모든 AI 결과에 "AI 생성" + 검증 상태. Mock은 "테스트용(Mock) 결과" | Mock: S-04 질의응답·요약 화면에 [AI 생성][테스트용(Mock) 결과] 배지(QA-008·QA-010). Ollama(QA-019): 요약 화면 "AI 생성"+모델명 exaone3.5:2.4b+키워드 원문 대조 5/5(Mock 배지 없음), 질의응답·이력 상세에 [근거 확인됨][AI 생성] 배지와 근거 카드. 증거 `tests/qa/evidence/QA-019/`com01_*.png | PASS |  |
| TC-COM-02 | CODING_CONVENTION | API | — | 일부러 오류 유발(F01-E01, F03-E10 등) | — | 응답 본문이 `{code, message}`, 스택트레이스 없음 | (QA-019) 미지원 확장자 400·빈 파일 400·없는 문서 질문 404·빈 질문 400·깨진 JSON 400·없는 경로 404·없는 문서 404 — 7건 모두 본문이 `{code, message}`뿐, 스택트레이스·예외 클래스명 없음. 증거 `tests/qa/evidence/QA-019/`com02_error_format.txt | PASS |  |
| TC-COM-03 | 안정성 | 수동 | 서버 실행 중 | MySQL80 서비스 중지 → 등록·검색·질문 → 재시작 → 재시도 | DOC-C, Q01 | 중지 중: 일관된 5xx 오류 안내. 재시작 후: 정상 동작 | 미실행. MySQL80은 MAIN·CODE·QA가 함께 쓰는 공유 서비스이고, 마감 당일 MAIN이 시연 영상을 녹화 중이었다. 서비스를 멈추면 다른 세션 작업을 깨뜨리고 관리자 권한도 필요해 실행하지 않았다. 대체 근거 없음 | 미실행 |  |
| TC-COM-04 | 공고문 3.1 | 수동 | 제출 직전 | 저장소 샘플·DB 시드 전수 확인 | — | 실제 개인정보·기관 자료·저작권 문서 없음 | (QA-019) samples 5개(TXT 3·PDF 2, PDF는 원본 HTML로 확인)와 평가 문서 4개(PDF는 원본 HTML·앱 추출 Chunk로 확인) 모두 "가상 문서" 고지 있음. 주민번호·휴대전화·이메일 패턴 0건. 저장소에 DB 시드 파일 없음. 증거 `tests/qa/evidence/QA-019/`com04_sample_scan.txt | PASS |  |
| TC-COM-05 | F-01-03, F-02, F-05-01 (D-89) | 수동 | `./gradlew bootRun`(MySQL)으로 스키마 생성(D-90) | `SHOW CREATE TABLE chunk`, `summary`, `answer`, `question`, `answer_evidence`, `document` 실행 | — | `chunk.text`·`summary.text`·`answer.text` = longtext, `question.text`·`answer_evidence.quote` = text, `summary.keywords_json` = json, `document.file_type` varchar(10), `answer.status` varchar(30), `answer.question_id` UNIQUE. tinytext·enum(...)이 있으면 FAIL(DEF-001·002) | `SHOW CREATE TABLE`(QA 읽기 도구 `tests/qa/tools/QaDbCheck.java`): chunk·summary·answer.text = longtext, question.text·answer_evidence.quote = text, summary.keywords_json = json, document.file_type varchar(10), answer.status varchar(30), answer.question_id UNIQUE. tinytext·enum 없음 | PASS |  |

## 집계

| 구분 | 정상 | 예외 | 합계 | API | JUnit 검토 | 수동 | 기타 |
|---|---|---|---|---|---|---|---|
| F-01 | 4 | 8 | 12 | 11 | 0 | 1 | 0 |
| F-02 | 4 | 4 | 8 | 7 | 0 | 1 | 0 |
| F-03 | 5 | 11 | 16 | 12 | 2 | 2 | 0 |
| F-04 | 6 | 6 | 12 | 11 | 0 | 1 | 0 |
| F-05 | 4 | 2 | 6 | 6 | 0 | 0 | 0 |
| 비기능·공통 | 10 | — | 10 | 2 | 0 | 7 | 1 |
| **합계** | **33** | **31** | **64** | **49** | **2** | **12** | **1** |

- 방식 열에 "API / JUnit", "API + 수동"처럼 둘 이상 적힌 케이스는 API로 셌다. "기타"는 다른 TC 결과로 판정하는 TC-NFR03-02다.
- QA_TASK 필수 예외 9종 매핑: 미지원 확장자 F01-E01 / 빈 파일 F01-E02 / 20MB 초과 F01-E03 / 스캔 PDF F01-E04 / 점수 0 → NO_EVIDENCE F03-E01 / 위조 chunkId F03-E03 / 원문에 없는 quote F03-E04 / AI 실패 → AI_ERROR 이력 F03-E07·F05-02 / 사용 중인 분류 F04-E03

### 판정 집계 (v1.0 최종, 2026-12-05)

| 구분 | PASS | PASS(부분) | PASS(대체 조건) | FAIL | 미실행 | 해당 없음 | 합계 |
|---|---|---|---|---|---|---|---|
| F-01 | 12 | 0 | 0 | 0 | 0 | 0 | 12 |
| F-02 | 6 | 1 | 1 | 0 | 0 | 0 | 8 |
| F-03 | 12 | 3 | 1 | 0 | 0 | 0 | 16 |
| F-04 | 11 | 0 | 0 | 0 | 0 | 1 | 12 |
| F-05 | 6 | 0 | 0 | 0 | 0 | 0 | 6 |
| 비기능·공통 | 8 | 0 | 0 | 1 | 1 | 0 | 10 |
| **합계** | **55** | **4** | **2** | **1** | **1** | **1** | **64** |

- PASS에는 PASS(JUnit)·PASS(Mock)·PASS (기대값 정정)을 포함했다.

| TC ID | 판정 | 사유(한 줄) |
|---|---|---|
| TC-NFR01-01 | FAIL(최종=1차, 목표 85% 미달) | 실제 AI 정확도(엄격) 25.0% < 목표 85% (최종=1차 평가, 결함 아님) |
| TC-COM-03 | 미실행 | MySQL 서비스 중지 시험 미실행 — 공유 DB 서비스이고 시연 녹화 중, 관리자 권한 필요 |
| TC-F02-02 | PASS(부분: 틀린 문장 1·핵심 누락) | 실제 AI 요약에 틀린 문장 1(DOC-A '열람실 매일')·핵심 누락 4. 키워드 20/20 일치, 인젝션 없음 |
| TC-F03-02 | PASS(부분) | 근거 위치 표시 중 TXT '문단 N'은 API로만 확인, 화면 미확인 |
| TC-F03-03 | PASS(부분) | '검색 결과 외 Chunk 원문 없음'을 직접 단언하는 JUnit 없음(코드 검토로 확인) |
| TC-F03-E03 | PASS(부분) | '존재하지만 다른 문서의 Chunk' 위조 경우는 미실행(같은 후보 검사 경로) |
| TC-F02-E01 | PASS(대체 조건: 연결 불가 포트) | Ollama 실제 중지 대신 리슨 없는 포트로 연결 불가 재현(사용자 Ollama 보호) |
| TC-F03-E07 | PASS(대체 조건: 연결 불가 포트) | Ollama 실제 중지 대신 리슨 없는 포트로 연결 불가 재현(사용자 Ollama 보호) |
| TC-F04-E03 | 해당 없음 (API 없음 확인) | 분류 삭제 API가 설계상 없음(D-76), 404 확인 |
