# GIT_CONVENTION — Git 및 브랜치 관리 규칙

> 관리: MAIN. 출처: 사용자 지시 "Git 및 브랜치 관리 규칙"(2026-12-02). 모든 세션(MAIN·CODE·QA)에 동일하게 적용한다.
> 이 문서는 DECISIONS D-87(이전 커밋 규칙 초안)을 **대체**한다.
> 원격 저장소: https://github.com/Yongb15/DocuMind-AI (Public, D-85)

## 1. 브랜치 전략 (간소화된 Git Flow)
| 브랜치 | 용도 | 기준 | 병합 대상 |
|---|---|---|---|
| `main` | 최종 제출 가능한 안정 버전 | — | — |
| `develop` | 개발·검증 결과 통합 | main | main(MAIN만) |
| `feature/*` | 기능 개발 | 최신 develop | develop(PR) |
| `fix/*` | 버그·결함 수정 | 최신 develop | develop(PR) |
| `docs/*` | 설계 문서·보고서 | 최신 develop | develop(PR) |
| `test/*` | 테스트 코드·검증 자료 | 최신 develop | develop(PR) |
| `refactor/*` | 코드 구조 개선 | 최신 develop | develop(PR) |
| `chore/*` | 초기화·환경설정 | 최신 develop | develop(PR) |

## 2. 브랜치 생성 규칙
- 모든 일반 작업 브랜치는 **최신 develop**을 기준으로 만든다.
- 브랜치 하나는 작업 목적 하나만 가진다.
- 브랜치 이름은 영문 소문자와 하이픈만 쓴다. 기능 브랜치에는 가능하면 요구사항 ID를 넣는다.
- 같은 브랜치를 여러 세션이 동시에 체크아웃하지 않는다. **세션마다 자기 worktree를 쓴다**(4절).
- 작업 전에 Orca나 다른 세션이 만든 worktree와 브랜치를 확인한다. 다른 세션의 worktree는 삭제하거나 변경하지 않는다.

### 계획된 브랜치 (작업 ID 대응)
| 브랜치 | 세션 | 작업 |
|---|---|---|
| `docs/project-design` | MAIN | 설계 문서, CLAUDE.md, 관리 문서 (Orca 지정) |
| `chore/project-init` | CODE | 개발 환경·골격, CODE-002 (Orca 지정) |
| `test/test-cases` | QA | TC·AI 검증 데이터, QA-001~003 (Orca 지정) |
| `feature/f01-document-upload` | CODE | CODE-003 |
| `feature/f04-document-search` | CODE | CODE-004 |
| `feature/f03-document-qa` | CODE | CODE-005 |
| `feature/f05-query-history` | CODE | CODE-006 |
| `feature/f02-ai-summary` | CODE | CODE-007 |
| `feature/frontend` | CODE | 화면 6개 (기능별로 나눠도 됨) |
| `feature/ollama-integration` | CODE | CODE-009 |
| `test/ai-validation`, `test/integration` | QA | QA-005 이후 |
| `fix/<결함요약>` | CODE | DEFECTS의 DEF-xxx 수정 |
| `docs/<보고서명>` | MAIN | ⑦⑧⑨ 보고서 등 |

## 3. 세션별 권한
| 세션 | 사용 브랜치 | 할 수 있는 일 | 금지 |
|---|---|---|---|
| MAIN | main, develop, `docs/*` | 브랜치 계획·작업 분배, PR 검토, QA 결과 확인, develop 병합, 최종 main 병합 | 기능 코드 구현 |
| CODE | `feature/*`, `fix/*`, `refactor/*`, `chore/*` | 소스 구현, 단위 테스트, 기능 단위 커밋, PR 생성 | main·develop 직접 push |
| QA | `test/*` | 테스트 코드·검증 데이터, 리뷰·테스트, 결함 보고, 재검증 | 앱 소스 임의 수정, main·develop 직접 push |

## 4. Worktree 배치 (세 세션 동시 작업)
| 세션 | 경로 | 브랜치 |
|---|---|---|
| CODE | `C:\Users\dydql\Desktop\새 폴더\DocuMind-AI` (기존 폴더 유지) | `chore/project-init` → 이후 feature/* |
| MAIN | `C:\Users\dydql\Desktop\새 폴더\DocuMind-AI-main` | `docs/project-design` |
| QA | `C:\Users\dydql\Desktop\새 폴더\DocuMind-AI-qa` | `test/test-cases` |

- 기존 폴더를 CODE에 배정하는 이유가 있다. CODE의 미커밋 코드 변경과 빌드 캐시(`.gradle`, `node_modules`), 로컬 비밀 설정(`backend/application-local.yml`, 커밋 금지)이 이 폴더에만 있다.
- 실행이 필요한 QA worktree에는 `application-local.yml`을 사용자가 따로 복사해 둔다. 이 파일은 저장소에 없다.

## 5. 커밋 메시지 (Conventional Commits)
형식: `type(scope): description` — 요구사항 ID가 있으면 scope나 본문에 넣는다.

| type | 용도 |
|---|---|
| feat | 신규 기능 |
| fix | 결함 수정 |
| docs | 문서 |
| test | 테스트 |
| refactor | 구조 개선 |
| style | 포맷 |
| chore | 기타 설정 |
| build | 빌드·의존성 |
| perf | 성능 |

예:
- `feat(f01): PDF·TXT 텍스트 추출기 Factory Method 구현`
- `fix(f03): 인용문 비교 시 공백 제거 (DOC-001)`
- `docs(design): 클래스 다이어그램 v0.2`
- `test(f03): EvidenceVerifier 예외 케이스 추가`

규칙:
- 서로 관계없는 작업을 한 커밋에 넣지 않는다.
- 커밋 본문 끝에 `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`를 붙인다.

## 6. 작업·병합 절차
1. MAIN이 작업 ID, 담당 세션, 요구사항 ID, 작업 범위를 지정한다(`docs/handoff/*_TASK.md`).
2. 담당 세션은 최신 develop을 기준으로 작업 브랜치를 만든다.
3. 지정된 범위 안에서 작업한다.
4. 변경 파일과 **실제** 테스트 결과를 확인한다.
5. 작업 단위로 커밋한다. 스테이징은 경로를 지정하고, `git add -A`는 쓰지 않는 것을 권장한다.
6. 작업 브랜치를 원격에 push한다.
7. develop을 대상으로 PR을 만든다(`gh pr create --base develop`). PR 본문에는 작업 ID, 요구사항 ID, 테스트 결과를 적는다.
8. QA가 검증한다(QA_REPORT).
9. 결함이 있으면 CODE가 수정하고 QA가 재검증한다.
10. MAIN이 검토한 뒤 develop에 병합한다.
11. 전체 통합 검증과 **사용자 검토**를 마친 뒤 MAIN이 main에 병합한다.

## 7. 금지 사항
- `git push --force`, `git reset --hard`·`git clean -fd` 임의 실행
- 다른 세션의 작업 삭제·덮어쓰기, 충돌 시 다른 세션의 변경 임의 제거
- 사용자 승인 없는 브랜치·worktree 삭제
- main·develop에서 직접 기능 개발
- 검증되지 않은 코드의 최종 병합
- API 키·비밀번호 등 민감 정보 커밋(Public 저장소)
- 실제로 실행하지 않은 테스트를 성공으로 기록

충돌이 나면 원인과 영향 범위를 분석해 MAIN에 보고한다.

## 8. Git 제외 대상 (.gitignore)
- 포함(제외 대상): `node_modules/`, `dist/`, `build/`, `out/`, `.gradle/`, `.idea/`, `.vscode/`, `.env`, `**/application-local.yml`(실제 비밀번호), `*.log`, 임시 파일, `uploads/`(업로드된 실제 문서), 로컬 AI 모델 파일(`*.gguf`, `models/`), 테스트 임시 산출물, `references/`(교수자 배포 자료, 저작권)
- 버전 관리 대상: Gradle Wrapper, 의존성 잠금 파일(`package-lock.json`), 가상 샘플 데이터, 제출용 문서

## 9. 작업 전 상태 확인 (모든 세션)
```
git status
git branch --show-current
git worktree list
git log -5 --oneline
```
기존 변경사항이 있으면 초기화하거나 삭제하지 않는다. 내 작업이 아니면 MAIN에 보고한다.

---

## 10. 현재 상태 분석 (2026-12-02 21:30경, MAIN 확인)
| 항목 | 상태 |
|---|---|
| 로컬 브랜치 | `main` 1개 |
| 원격 브랜치 | `origin/main` (acfa037 "프로젝트 초기 구성" — MAIN이 사용자 요청으로 생성·푸시) |
| worktree | 1개: `DocuMind-AI` [main] — **세 세션이 같은 폴더를 공유** |
| Orca | 화면에 세션별 브랜치(MAIN `docs/project-design`, CODE `chore/project-init`, QA `test/test-cases`)가 지정되어 있으나 저장소에 해당 브랜치·worktree는 **아직 없음**. Orca 설정 폴더에서도 worktree 기록 미발견 |
| 미커밋 변경 | MAIN 문서 6개(CLAUDE.md, DECISIONS, 04, 05, class-diagram.puml/png), CODE 코드 4개(domain Answer·Chunk·Summary, DomainMappingTest) |
| 규칙 위반 사항 | 초기 커밋 acfa037이 main에 직접 들어감(규칙 도입 전). 해당 커밋을 develop의 시작점으로 사용하고 이력은 수정하지 않는다 |

## 10-1. 예외: 스택 브랜치 (2026-12-02 MAIN 결정)
브랜치 구성 전에 진행된 CODE-002·003·004 작업은 서로 의존한다. 그래서 다음 순서의 스택 브랜치를 예외로 허용한다.
- 순서: `chore/project-init` → `feature/f01-document-upload` → `feature/f04-document-search`
- 각 PR의 base는 develop이다. 본문에 선행 PR을 적는다.
- MAIN은 앞 PR부터 차례로 병합한다.
- 이후 작업 브랜치는 원칙대로 최신 develop에서 만든다.

## 11. 브랜치·worktree 구성 계획 (사용자 승인 후 MAIN 실행)
**진행 현황(2026-12-02)**
- ✅ 2. develop 생성·push
- ✅ 3-1·3-2. docs/project-design 커밋 924179e, 894414a, 8646c52 push. PR #1(→develop) 생성
- ✅ PR #1 병합: 사용자가 직접 병합(2026-12-02 21:39, d537f3b). MAIN의 자기 PR 병합은 자동 권한 검사에서 차단되므로 develop 병합은 당분간 사용자가 수행하거나 권한을 허용한다
- ✅ 3-3. 공유 폴더를 `chore/project-init`(origin/develop 기준)으로 전환. 미커밋 변경은 보존했고, 실수로 develop에 push하지 않도록 upstream을 해제
- ✅ 4. `DocuMind-AI-main` [docs/project-design], develop으로 fast-forward
- ✅ 5. `DocuMind-AI-qa` [test/test-cases], develop 기준
- ⏳ QA 미커밋 파일 이관(QA 수행), CODE 스택 브랜치 커밋(CODE 수행)
- 3-3 이후는 PR #1 병합 후 진행한다. QA의 미커밋 파일(DEFECTS, TEST_CASES, QA_REPORT, tests/qa/evidence 등)은 QA가 QA worktree로 복사해 커밋한다. 복사가 같은지 확인한 뒤 공유 폴더의 해당 파일을 QA가 직접 되돌린다.

**원 계획**
기존 커밋과 미커밋 변경을 모두 보존한다. 어떤 브랜치도 삭제하거나 다시 만들지 않는다.

1. **사전 조치**: CODE·QA에 커밋·push·브랜치 전환 보류를 통지한다. ✅ 2026-12-02 통지 완료
2. `git branch develop main` → `git push -u origin develop`. 이때 develop = acfa037이다.
3. 공유 폴더(`DocuMind-AI`)에서 다음을 순서대로 한다.
   1. `git switch -c docs/project-design`. 미커밋 변경은 그대로 따라온다.
   2. **MAIN 소유 파일만** 경로를 지정해 커밋하고 push한다.
   3. `git switch -c chore/project-init develop`.
   - 이렇게 하면 CODE의 미커밋 코드 4개는 working tree에 그대로 남는다. MAIN 문서는 docs 브랜치에 커밋되어 있으므로 안전하다.
4. `git worktree add ../DocuMind-AI-main docs/project-design` → MAIN 작업 폴더
5. `git worktree add -b test/test-cases ../DocuMind-AI-qa develop` → QA 작업 폴더. QA 산출물은 이미 acfa037에 포함되어 있다.
6. 이 작업이 끝나면 세션 작업 폴더를 재지정해야 한다. **사용자가 Orca에서 MAIN·QA 세션의 작업 경로를 새 worktree로 바꾼다.** 실행 중인 세션은 작업 경로를 스스로 바꿀 수 없다.
   - 재지정 전까지 MAIN·QA는 공유 폴더의 파일을 수정하지 않는다.
7. `develop` 브랜치 보호(직접 push 금지)는 GitHub 설정으로 걸 수 있다. 선택 사항이며 사용자 판단에 맡긴다.
