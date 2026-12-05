# QA-009 실행 정보 (D-96)

- 빌드 대상: PR #11 feature/f05-query-history, 커밋 af16f72ffeaddea43ce87d6cbe29ac33ac638745 (git archive → scratchpad 사본 빌드, 105/105)
- 서버: bootJar, 포트 **8080**, Mock normal, 기동 22:03:33, 작업 디렉터리 DocuMind-AI/backend, MySQL documind(공유)
- 화면: 같은 사본의 Vite **5173**(기본 proxy → 8080), QA가 띄운 headless Chrome 9222(QA user-data-dir)에서 새 탭으로만 작업
- 기동 전 8080·5173·9222가 비어 있음을 확인함
- 이 서버가 처리한 질문 id: 33 34 35 36 37 38 39 
  - 33·34: 첫 실행. 34는 "[QA] 우주정거장 발사 일정"인데, [QA]의 qa 토큰이 검색에 걸려 VERIFIED가 됨. 스크립트 설계 오류이며 제품 결함이 아님
  - 35~37: createdAt 정밀도 확인용, 38·39: 수정한 스크립트의 재실행분
  - 검색 0건 질문에는 전각 접두사 ［ＱＡ］를 씀
- 질문 40·41([CODE] 접두)은 CODE 세션이 자기 서버(18080)로 공유 DB에 만든 것이다. QA 서버 로그에는 없다. 화면 페이지 2에서 id 21·20이 다시 보인 것은 이 두 건이 들어오며 페이지 경계가 밀렸기 때문이다
