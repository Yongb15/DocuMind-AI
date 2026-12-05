# QA-011 실행 정보 (D-96)

- 검증 대상: PR #16 feature/samples-readme, head **fbdfe27** (MAIN 지시 기준). develop(병합 #20 이전 시점)과 `git merge-tree` 충돌 없음
- 새 PC 가정: GitHub에서 `git clone --branch feature/samples-readme`로 새로 받은 사본을 쓴 순서대로 따라 했다(QA 스크래치 폴더)
  - 환경: Windows 11, 기본 `JAVA_HOME` = JDK 17(README "17이어도 된다" 확인용), JDK 21 설치됨, Node 22.14.0 / npm 10.9.2, Git Bash
  - README 2절 DB 준비(CREATE DATABASE·USER·GRANT)는 **미실행**: QA는 공유 DB에 SELECT/SHOW만 쓴다. 기존 `documind` DB를 썼다
  - `application-local.yml`은 만들지 않았고 열어 보지 않았다. ① 없음 상태로 `./gradlew bootRun` → 6절 1행 증상 확인 ② 실행은 clone이 만든 bootJar를 작업 디렉터리 DocuMind-AI/backend에서 띄워 기존 설정을 Spring이 자동으로 읽게 했다
- 빌드: clone에서 `./gradlew build` 성공(테스트 127개, 실패·오류 0, SampleDocumentsTest 2개 포함). `npm install`·`npm run build` 성공
- 서버: bootJar 포트 **8080**(2026-12-05 12:19:16 기동, PID 9532, Mock normal), Vite `npm run dev` **5173**(clone, 기본 proxy → 8080). 기동 전 두 포트 비어 있음 확인, 점검 후 두 프로세스만 종료
- 화면: QA headless Chrome 9222의 새 탭(점검 후 닫음)
- QA 데이터: 문서 id 34~38(API, 제목 "[QA] 샘플 …"), 39(화면 업로드, "[QA] 화면 샘플 연구실_안전관리_매뉴얼"), 질문 id 76~83(API), 화면 질문 1건(전각 "［ＱＡ］" 접두사)

| 파일 | 내용 |
|---|---|
| api_samples_result.txt | `tests/qa/api/f01_samples.py` 결과(업로드·위치 표기·README 질문 예시) |
| bootrun_without_db_config.txt | 설정 파일·환경변수 없이 bootRun 했을 때의 오류 줄 |
| clone_build_tail.txt | clone 빌드·프런트 빌드 마지막 줄 |
| S-03_sample_pdf_upload.png | 화면 [문서 등록]으로 PDF 샘플 업로드 후 상세(쪽 표기) |
| S-04_sample_question_pdf.png | README 예시 질문 화면 결과(DEF-006: 3쪽이 아닌 2쪽 인용) |
