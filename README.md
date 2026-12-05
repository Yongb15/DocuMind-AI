# DocuMind AI

공공·연구·교육기관용 문서 요약 및 Q&A 지식베이스 (융합 SW 모델설계 기말 대체 PBL, 과제 10)

## 기능
- F-01 PDF·TXT 업로드, 텍스트 추출·분할 저장
- F-02 문서별 AI 요약·핵심 키워드
- F-03 문서 기반 Q&A (근거 문서·위치 표시, 근거 검증)
- F-04 분류·태그 관리 및 검색
- F-05 질의 이력 저장·조회

## 기술 스택
React + Vite / Java 21, Spring Boot, Gradle, Spring Data JPA / MySQL 8 / Apache PDFBox / Ollama + LG EXAONE(모델 확정 예정) / JUnit 5

## 폴더 구조
| 경로 | 내용 |
|---|---|
| `backend/`, `frontend/` | 소스코드 |
| `samples/` | 가상 샘플 문서 |
| `docs/deliverables/` | 제출 산출물 ①~③ |
| `docs/design/` | ④⑤, 코딩 규칙, 다이어그램 |
| `docs/management/`, `docs/handoff/` | 진행 관리, 세션 간 작업 전달 |
| `docs/qa/`, `tests/qa/` | 테스트 계획·케이스·평가셋 |
| `docs/ai-log/` | AI 활용 로그 |
| `references/` | 과제 공고문, 주제 안내서 |

## 실행 방법

> 이 절은 CODE 세션이 작성했다(2026-12-03 기준). 기능별 구현 상태는 `docs/handoff/CODE_REPORT.md`에서 확인한다.

### 1. 준비물
| 항목 | 버전 | 비고 |
|---|---|---|
| JDK | 21 | 기본 `JAVA_HOME`이 17이어도 된다. Gradle toolchain이 설치된 JDK 21을 찾아 쓴다 |
| Node.js / npm | 22 이상 / 10 이상 | 프론트엔드 개발 서버·빌드 |
| MySQL | 8.0 | 앱 실행 시 필요. **빌드·테스트에는 필요 없다**(H2 사용) |
| Ollama + 모델 | 미정 | 아직 연동 전이다. 기본값은 `Mock` AI(아래 4절) |

Gradle은 따로 설치하지 않는다. 저장소에 있는 Gradle Wrapper(`backend/gradlew`)를 쓴다.

### 2. 데이터베이스 준비 (최초 1회)
```sql
CREATE DATABASE documind CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'documind'@'localhost' IDENTIFIED BY '비밀번호';
GRANT ALL PRIVILEGES ON documind.* TO 'documind'@'localhost';
```
그다음 `backend/application-local.yml.example`을 같은 폴더에 `application-local.yml`로 복사하고 계정을 적는다.
이 파일은 `.gitignore` 대상이라 **커밋되지 않는다**. 파일 대신 환경변수 `DB_USERNAME`, `DB_PASSWORD`를 써도 된다.
테이블은 앱이 처음 실행될 때 자동으로 만든다(`ddl-auto: update`).

### 3. 실행
백엔드와 프론트엔드는 **터미널을 2개** 열어 각각 실행한다(둘 다 계속 켜 두어야 한다). 명령은 저장소 최상위 폴더에서 시작한다.
```bash
# 터미널 1 — 백엔드 (http://localhost:8080)
cd backend
./gradlew bootRun          # Windows CMD: gradlew.bat bootRun

# 터미널 2 — 프론트엔드 (http://localhost:5173, /api 요청은 8080으로 전달)
cd frontend
npm install
npm run dev
```
브라우저에서 http://localhost:5173 을 연다. 시작 화면은 문서 목록이다.
`samples/` 폴더의 가상 문서를 [문서 등록]으로 올리면 바로 시연할 수 있다(`samples/README.md`에 질문 예시가 있다).

- 포트를 바꿔 실행할 때: 백엔드는 `./gradlew bootRun --args="--server.port=18080"`, 프론트는 `DOCUMIND_API_TARGET=http://localhost:18080 npx vite --port 15173`.
  여러 세션이 동시에 작업할 때의 포트 배정은 `CLAUDE.md` 9-1을 따른다.

#### 사용할 때 알아 둘 점
- 문서 목록의 검색어는 **제목과 AI 요약 키워드**에서 찾는다. 요약 키워드 중 **"원문 미확인"으로 표시된 단어도 검색에 사용된다**(D-97). 원문에 없는 낱말로 문서가 검색될 수 있으니, 결과는 원문 조각으로 확인한다.
- 질의응답의 "근거 확인됨"은 AI가 인용한 문장이 원문에 실제로 있다는 뜻이며, 답변 내용이 맞다는 보장은 아니다.

### 4. AI 설정 (Mock / Ollama)
기본값은 테스트 대역인 **Mock AI**다(모델 없이 실행·시험 가능). 화면의 AI 결과에는 "AI 생성"과 "테스트용(Mock) 결과" 표시가 붙는다.
실제 모델은 Ollama로 바꿔 쓴다(아래 "Ollama(실제 모델)로 전환", 모델은 `exaone3.5:2.4b` — D-50 확정, 2026-12-05).

| 환경변수 | 기본값 | 설명 |
|---|---|---|
| `DOCUMIND_AI_PROVIDER` | `mock` | `mock`(테스트 대역) 또는 `ollama`(실제 모델) |
| `DOCUMIND_AI_MOCK_SCENARIO` | `normal` | 검증 장치 시연·시험용 응답. `not-answerable`, `forged-chunk-id`, `quote-not-in-source`, `partial-forged`, `empty-evidence`, `broken-json`, `exception`, `timeout`, `summary-unknown-keyword` |
| `DOCUMIND_AI_MODEL`, `DOCUMIND_AI_BASE_URL` | (빈 값), `http://localhost:11434` | Ollama 모델명과 주소. 모델명 예: `exaone3.5:2.4b` |
| `DOCUMIND_AI_TIMEOUT` | `60s` | Ollama 응답을 기다리는 최대 시간(예: `120s`). 넘으면 "AI 응답 시간 초과"로 처리한다. `application.yml`의 `documind.ai.timeout`을 환경변수로 덮어쓴다 |

예: 근거가 위조된 AI 답변을 서버가 걸러 내는지 보려면 아래처럼 실행한 뒤 질문한다. 결과는 "근거 불일치"로 표시되고 답변 본문은 보이지 않는다.
```bash
cd backend
DOCUMIND_AI_MOCK_SCENARIO=partial-forged ./gradlew bootRun                 # Git Bash / macOS / Linux
$env:DOCUMIND_AI_MOCK_SCENARIO="partial-forged"; ./gradlew bootRun         # PowerShell
set DOCUMIND_AI_MOCK_SCENARIO=partial-forged && gradlew.bat bootRun        # Windows CMD
```
PowerShell의 `$env:` 설정은 그 창을 닫을 때까지 유지된다. 기본값으로 돌아가려면 `Remove-Item Env:DOCUMIND_AI_MOCK_SCENARIO`.

#### Ollama(실제 모델)로 전환
코드는 바꾸지 않고 환경변수만 바꾼다(`OllamaAdapter`가 `/api/generate`를 `format: json`, `temperature: 0`으로 호출).
```bash
ollama pull exaone3.5:2.4b                 # 모델 내려받기(약 1.6GB, 최초 1회)
curl http://localhost:11434/api/tags       # Ollama가 실행 중인지 확인(모델 목록이 나오면 정상)
cd backend
DOCUMIND_AI_PROVIDER=ollama DOCUMIND_AI_MODEL=exaone3.5:2.4b ./gradlew bootRun
# PowerShell: $env:DOCUMIND_AI_PROVIDER="ollama"; $env:DOCUMIND_AI_MODEL="exaone3.5:2.4b"; ./gradlew bootRun
```
- **Windows**: Ollama 앱을 설치하면 백그라운드에서 이미 실행된다. 이 상태에서 `ollama serve`를 또 실행하면
  `Error: listen tcp 127.0.0.1:11434: bind: Only one usage of each socket address (protocol/network address/port) is normally permitted.`
  가 나오는데, 이미 실행 중이라는 뜻이므로 `ollama serve`는 생략하면 된다. macOS·Linux에서 백그라운드 실행이 아니면 `ollama serve`로 먼저 켠다.
- `DOCUMIND_AI_MODEL`을 비워 두면 앱이 시작되지 않고 이유를 알려 준다.
- Ollama가 꺼져 있거나 응답이 `DOCUMIND_AI_TIMEOUT`(기본 60초)을 넘으면 질문은 "AI 오류" 상태로 저장되고, 요약은 오류 응답(시간 초과 504, 그 밖의 실패 502)이 되며 기존 요약은 유지된다.
- 화면의 "테스트용(Mock) 결과" 배지는 Ollama로 실행하면 사라지고, "AI 생성" 표시만 남는다.
- 실제 Ollama 연결은 2026-12-05 `exaone3.5:2.4b`로 확인했다(QA-014). 개발 노트북에서 MAIN이 잰 질의응답 1건 응답 시간은 약 3초였다(사양에 따라 다르다).

### 5. 빌드와 테스트
저장소 최상위 폴더에서 한 터미널로 차례로 실행한다.
```bash
cd backend && ./gradlew build && cd ..     # 컴파일 + JUnit 테스트(H2, MySQL·Ollama 불필요)
cd frontend && npm test && npm run build && cd ..   # 프론트 단위 테스트(Node 내장 node:test) + 프로덕션 번들 → frontend/dist
```
테스트 결과 보고서는 `backend/build/reports/tests/test/index.html`에 생긴다.

### 6. 자주 나는 문제
| 증상(실제 문구) | 원인과 해결 |
|---|---|
| 백엔드가 시작되지 않고 로그에 `Access denied for user '${DB_USERNAME}'@'localhost'` | `application-local.yml`이 없고 환경변수 `DB_USERNAME`·`DB_PASSWORD`도 없다 → 2절 |
| 백엔드 로그에 `Access denied for user 'documind'@'localhost'` | 계정은 읽었지만 비밀번호가 틀리거나 계정이 없다 → 2절의 SQL과 `application-local.yml` 값 확인 |
| 화면에 `서버에 연결할 수 없습니다. 백엔드 실행 상태를 확인해 주세요. (SERVER_UNREACHABLE)` | 백엔드가 꺼져 있거나 포트가 다르다 → 터미널 1의 백엔드 실행, 3절 포트 설정 확인. (프론트 서버까지 꺼져 있으면 페이지 자체가 열리지 않는다 → 터미널 2의 `npm run dev` 확인) |
| TXT 업로드 시 `파일을 읽을 수 없습니다. 손상된 파일인지 확인하고, TXT는 UTF-8로 저장해 주세요. (UNREADABLE_FILE)` | 파일이 UTF-8이 아니다(예: 메모장의 ANSI). UTF-8로 다시 저장 |
| PDF 업로드 시 `내용이 없는 문서입니다. (빈 파일이거나, 글자를 추출할 수 없는 스캔 이미지 PDF입니다.) (EMPTY_DOCUMENT)` | 글자 레이어가 없는 스캔 이미지 PDF다(OCR은 범위 밖) |
| 백엔드 로그에 `Web server failed to start. Port 8080 was already in use.` | 이미 8080을 쓰는 프로그램이 있다. `bootRun`을 멈춘 뒤 Gradle만 종료되고 java 프로세스가 남은 경우가 많다 → 작업 관리자에서 해당 java를 종료하거나 3절처럼 포트를 바꿔 실행 |
