# QA-018 실행 정보 — PR #37(FIX-004)·PR #40(DEF-007) 검증

| 항목 | 값 |
|---|---|
| 일시 | 2026-12-05 13:00~13:10 (KST) |
| 대상 | PR #37 `fix/client-unreachable-message` e6400cc, PR #40 `fix/ollama-timeout` 8034171 |
| 단독 빌드 | #40 사본 `./gradlew build` 148/148. #37 사본 `npm ci` → `npm test` 10/10, `npm run build` 성공 |
| 병합 트리 | develop 7625673 + #40 + #37 (`git merge-tree`, 충돌 없음, tree cf3d7cf). `./gradlew build` 153/153, `npm test` 10/10 |
| 실행 | 병합 트리 bootJar 8080(QA), Vite 5173(병합 트리 frontend, proxy → 8080). DB 공유 `documind`. QA 데이터: 질문 id 125·127(전각 "［ＱＡ］"), 문서 40([QA]) 요약 재생성 시도(실패라 기존 요약 유지) |
| E_timeout | provider=ollama, model=qa-dummy, base-url=http://localhost:11998 (`QA-014/slow_server.py`: 연결만 받고 응답 없음), `DOCUMIND_AI_TIMEOUT=3s` |
| C_no_server | provider=ollama, model=qa-dummy, base-url=http://localhost:11999 (리슨 없음), timeout 3s |
| 사용자 Ollama(11434) | 사용하지 않음 |

| 파일 | 내용 |
|---|---|
| api_timeout.txt | E_timeout·C_no_server API 결과(`tests/qa/api/f03_ollama_wiring.py`) |
| timeout_exception_chain.txt | E_timeout 서버 로그 예외 사슬(DEF-007 때와 같은 사슬이 이제 AI_TIMEOUT) |
| s1_summary_504_ai_timeout.png | 백엔드 504 AI_TIMEOUT → 화면에 서버 메시지 "Ollama 응답 시간이 초과되었습니다. (AI_TIMEOUT)" |
| s2_backend_down_unreachable.png | 백엔드 꺼짐(Vite proxy 502, 본문 0바이트) → "서버에 연결할 수 없습니다. 백엔드 실행 상태를 확인해 주세요. (SERVER_UNREACHABLE)" |
| s3_summary_502_ai_error.png | 백엔드 502 AI_ERROR → 화면에 서버 메시지 "Ollama 서버에 연결할 수 없습니다. (AI_ERROR)" (연결 불가 문구로 바뀌지 않음) |
