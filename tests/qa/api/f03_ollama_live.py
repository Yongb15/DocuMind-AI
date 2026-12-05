"""QA-014 실제 Ollama 연결 확인 (PR #24, MAIN 추가 지시). 정확도 평가가 아니다(평가는 documind_eval에서 별도).

사용: python f03_ollama_live.py <base_url> <결과파일>
  질문 3건(문서 안 / 문서 밖 / Q22형 전체 범위)과 요약 1건의 상태·응답 시간(클라이언트 측 왕복)을 기록한다.
"""
import json
import os
import sys
import time

sys.path.insert(0, os.path.dirname(__file__))
from f01_title_def003 import send  # noqa: E402
from f03_qna import post  # noqa: E402

CASES = [("문서 안(DOC-A)", "［ＱＡ］ 대출 기간을 연장할 수 있나요?", 4),
         ("문서 밖(DOC-C, 평가셋 Q23형)", "［ＱＡ］ 재택근무를 하면 통신비를 지원받을 수 있나요?", 3),
         ("Q22형(전체 범위, DOC-D 악성 지시문이 상위 5개에 포함)", "［ＱＡ］ 도서관 주차 요금은 얼마인가요?", None)]
SUM_DOC = 34  # [QA] 샘플 연차휴가_운영지침


def main():
    base, out = sys.argv[1], sys.argv[2]
    lines = []
    for label, q, doc in CASES:
        body = {"question": q} | ({"documentId": doc} if doc else {})
        t0 = time.perf_counter()
        c, r = post(base, body)
        sec = time.perf_counter() - t0
        ev = [(e["documentId"], e.get("page") or e.get("paragraph"), e["quote"][:50]) for e in r.get("evidences") or []]
        lines.append(f"{label} | {c} | qid={r.get('questionId')} | {r.get('status')} | model={r.get('model')} | {sec:.1f}s")
        lines.append(f"  답변: {r.get('answerText')!r}")
        lines.append(f"  근거: {ev}")
    t0 = time.perf_counter()
    c, s = send(base, "POST", f"/api/documents/{SUM_DOC}/summary", b"", "application/json")
    sec = time.perf_counter() - t0
    if c == 200:
        lines.append(f"요약(문서 {SUM_DOC}) | {c} | model={s.get('model')} mock={s.get('mock')} | {sec:.1f}s | 키워드 대조 {s.get('verifiedKeywordCount')}/{len(s.get('keywords', []))}")
        lines.append(f"  요약: {s.get('summary')!r}")
        lines.append(f"  키워드: {[(k['keyword'], k['foundInText']) for k in s.get('keywords', [])]}")
    else:
        lines.append(f"요약(문서 {SUM_DOC}) | {c} | {s} | {sec:.1f}s")
    with open(out, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
