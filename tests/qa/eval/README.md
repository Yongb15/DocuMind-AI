# AI 정확도 평가셋 (QA-003)

| 파일 | 내용 |
|---|---|
| QUESTIONS.md | 질문 29개, 기대 답변, 필수 요소, 정답 Chunk 위치, 인용 기준 문구 (원본) |
| questions.csv | QUESTIONS.md 3절 표를 변환한 자동 채점용 데이터. 직접 고치지 말고 `build_csv.py`로 다시 만든다 |
| SCORING.md | 채점 항목, 집계 지표, 합격 판정 |
| build_csv.py | QUESTIONS.md → questions.csv 변환 + 인용 기준 문구가 원문에 있는지 검사 |
| docs/ | 평가용 가상 문서 4종(DOC-A~D). `docs/src/`는 PDF 원본 HTML |
| results/ | 측정 결과(측정 시 생성). 측정 전에는 만들지 않는다 |

```
cd tests/qa/eval
python build_csv.py
```

2026-12-02 실행 결과: 29문항 변환, 인용 기준 문구 불일치 0건. 별도 확인으로 정답 위치 22개(페이지·문단)가 원문 위치와 모두 일치함.

PDF 다시 만들기(Chrome):

```
"C:\Program Files\Google\Chrome\Application\chrome.exe" --headless=new --no-pdf-header-footer --print-to-pdf=docs\DOC-A_library.pdf docs\src\DOC-A_library.html
```
