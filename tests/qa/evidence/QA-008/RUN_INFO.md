# QA-008 실행 정보 (D-96: 브랜치·커밋·포트 기록)

- 빌드 대상: PR #10 feature/f03-document-qa, 커밋 dbb768d09d5b357232cc80640e6237f2830ff488 (git archive → scratchpad 사본 빌드)
- DB: MySQL documind(공유), 작업 디렉터리 DocuMind-AI/backend에서 jar 실행

| 로그 | 시나리오 | 포트 | 기동 시각 | 처리한 질문 id |
|---|---|---|---|---|
| server_broken-json.log | broken-json | 8080 | 21:50:07 | id=24 status=AI_ERROR  |
| server_empty-evidence.log | empty-evidence | 8080 | 21:49:16 | id=20 status=NO_EVIDENCE  |
| server_exception.log | exception | 8080 | 21:50:19 | id=25 status=AI_ERROR  |
| server_forged-chunk-id.log | forged-chunk-id | 8080 | 21:49:29 | id=21 status=INVALID_EVIDENCE  |
| server_normal.log | normal | 8080 | 21:48:47 | id=12 status=VERIFIED id=13 status=NO_EVIDENCE id=14 status=VERIFIED id=15 status=VERIFIED id=16 status=VERIFIED id=17 status=VERIFIED id=18 status=VERIFIED  |
| server_not-answerable.log | not-answerable | 8080 | 21:49:01 | id=19 status=NO_EVIDENCE  |
| server_partial-forged.log | partial-forged | 8080 | 21:49:55 | id=23 status=INVALID_EVIDENCE  |
| server_quote-not-in-source.log | quote-not-in-source | 8080 | 21:49:42 | id=22 status=INVALID_EVIDENCE  |
| server_summary-unknown-keyword.log | summary-unknown-keyword | 8080 | 21:50:43 | id=27 status=VERIFIED  |
| server_timeout.log | timeout | 8080 | 21:50:31 | id=26 status=AI_ERROR  |
| server_ui.log | ui | 8080 | 21:52:16 | id=28 status=VERIFIED id=29 status=NO_EVIDENCE  |
| server_ui2.log | ui2 | 18081 | 21:53:49 | id=31 status=INVALID_EVIDENCE  |
| server_ui3.log | ui3 | 18081 | 21:54:30 | id=32 status=AI_ERROR  |

- 질문 id 30은 CODE 세션 서버(feature/f02-ai-summary 빌드, 8080)가 처리했다(CODE 보고, 21:53:12). 무효로 보고 18081 포트에서 다시 실행했다(id 31).
- server_ui2/ui3는 8080 충돌을 피하려고 18081 포트에서 실행했다. 화면은 scratchpad 전용 Vite 설정(5174 → 18081)으로 확인했다(앱 코드 변경 없음).
- 21:47~21:49 CODE f05 서버 GET 가능성 검토: QA normal 서버는 21:48:47에 8080 바인딩에 성공했다(그 시각 8080은 비어 있었음). 판정에 쓴 POST id 12~29는 모두 위 QA 서버 로그에 남아 있다. CODE 서버가 응답했을 수 있는 것은 기동 대기용 `GET /api/tags` 확인뿐이며, 판정에는 쓰지 않았다.
- 화면 S-04 VERIFIED(id 28)와 원문 이동(GET /documents/4)은 server_ui(21:52:16 기동) 시간대다. 원문 이동 뒤 같은 서버가 id 29를 처리했으므로 그 사이 요청도 QA 서버가 받았다. CODE 서버 기동(21:52:54)보다 앞선다.
- QA-008에서 만든 질문: id 12~29, 31, 32. id 13·14·15·16은 평가셋 원문 질문(Q29·Q22·Q25·Q26)이라 [QA] 접두사가 없다(검색 동작을 그대로 보기 위함).
