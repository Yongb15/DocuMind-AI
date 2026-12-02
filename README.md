# DocuMind AI

공공·연구·교육기관용 문서 요약 및 Q&A 지식베이스 (융합 SW 모델설계 기말 대체 PBL, 과제 10)

> 이 README는 MAIN이 만든 초안이다. "실행 방법" 절은 CODE가 구현 후 작성한다.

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
(CODE 작성 예정)
