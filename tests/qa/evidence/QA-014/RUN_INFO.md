# QA-014 실행 정보 (D-96)

- 검증 대상: PR #24 feature/ollama-integration, head 3c3496f (OllamaAdapter + #16 병합분). develop과 `git merge-tree` 충돌 없음(tree cf3df3b)
- 빌드: 단독 140/140, 병합 트리 144/144(실패·오류 0)
  - 처음 빌드에서 SampleDocumentsTest 2건이 실패했다. QA가 `git archive`에 `samples/`를 빼먹었기 때문(NoSuchFileException `..\samples\…`)이다. `samples/`를 넣고 다시 빌드해 통과했다. 앱 결함 아님
- 서버: 병합 트리 bootJar, 포트 **8080**, 작업 디렉터리 DocuMind-AI/backend, MySQL documind. 시나리오마다 새로 띄우고, 끝나면 그 프로세스만 종료(`$S/qa014/run.sh`)

| 라벨 | 환경변수 | 기동 |
|---|---|---|
| A_default | (provider 기본 mock), MOCK_SCENARIO=normal | 성공 |
| B_ollama_no_model | PROVIDER=ollama, MODEL 없음 | 실패(의도) |
| C_no_server | PROVIDER=ollama, MODEL=qa-dummy, BASE_URL=http://localhost:11999 (리슨 없음) | 성공 |
| D_model_missing | PROVIDER=ollama, MODEL=qa-nonexistent-model, BASE_URL 기본(실제 Ollama 0.40.21) | 성공 |
| E_timeout | PROVIDER=ollama, MODEL=qa-dummy, BASE_URL=http://localhost:11998(`slow_server.py`: 연결만 받고 응답 없음), DOCUMIND_AI_TIMEOUT=3s | 성공 |
| F_live | PROVIDER=ollama, MODEL=exaone3.5:2.4b, BASE_URL 기본 | 성공 |

- 11434는 사용자가 띄운 Ollama다. QA는 종료하거나 설정을 바꾸지 않았다. "서버 없음"은 11434를 끄지 않고 비어 있는 11999 포트로 대신했다. 모델 목록은 GET /api/tags로만 조회했다
- QA 데이터: 질문 id 85~91(전각 "［ＱＡ］" 접두사), 문서 34에 exaone 요약 1행 생성, 문서 40 요약은 A에서 mock으로 재생성(C~E는 실패라 유지)
- F_live 응답 시간은 클라이언트 왕복 시간과 서버 로그(OllamaAdapter 소요)를 둘 다 적었다. 1회씩만 잰 값이라 성능 측정 결과가 아니다

| 파일 | 내용 |
|---|---|
| api_ollama_wiring.txt | A·C·D·E 결과(`tests/qa/api/f03_ollama_wiring.py`) |
| startup_no_model.txt | B 기동 실패 메시지 |
| timeout_exception_chain.txt | E 요약 실패의 예외 원인 사슬(DEF-007) |
| slow_server.py | E에서 쓴 무응답 서버 |
| ollama_live_result.txt / ollama_live_server_timing.txt | F 결과와 서버 측 소요 시간 |
