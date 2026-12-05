"""QA-014 OllamaAdapter 연결 실패 경로 점검 (PR #24). 실제 모델 응답 품질은 보지 않는다.

사용: python f03_ollama_wiring.py <base_url> <라벨> <기대 model> <기대 상태> <요약 기대 HTTP> <요약 기대 code> <결과파일(추가)>
  질문 1건(DOC-A 범위, 전각 ［ＱＡ］ 접두사)과 요약 1건(QA 문서 40, 이미 요약 있음)을 보낸다.
  확인: 500이 없는지, 이력에 기대 상태로 저장되는지, 요약 실패 시 기존 요약이 그대로인지(D-41).
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from f01_title_def003 import send  # noqa: E402
from f03_qna import post  # noqa: E402

DOC_A, SUM_DOC = 4, 40


def main():
    base, label, want_model, want_status, sum_http, sum_code, out = sys.argv[1:8]
    lines, res = [f"## {label}"], {"PASS": 0, "FAIL": 0}

    def check(name, ok, detail):
        k = "PASS" if ok else "FAIL"
        res[k] += 1
        lines.append(f"{k} | {label} | {name} | {detail}")

    c, r = post(base, {"question": "［ＱＡ］ 대출 기간을 연장할 수 있나요?", "documentId": DOC_A})
    qid = r.get("questionId") if isinstance(r, dict) else None
    check("질문 응답(500 없음)", c == 201 and r.get("status") == want_status and r.get("model") == want_model,
          f"{c} qid={qid} status={r.get('status')} model={r.get('model')} display={r.get('displayText')!r}")
    c2, h = send(base, "GET", f"/api/questions/{qid}", None, "application/json")
    check("이력 저장 = 응답", c2 == 200 and h.get("status") == want_status and h.get("answerText") == r.get("answerText"),
          f"{c2} status={h.get('status')}")
    c, before = send(base, "GET", f"/api/documents/{SUM_DOC}", None, "application/json")
    c, s = send(base, "POST", f"/api/documents/{SUM_DOC}/summary", b"", "application/json")
    got = (c, s.get("code") if isinstance(s, dict) else None)
    c3, after = send(base, "GET", f"/api/documents/{SUM_DOC}", None, "application/json")
    if sum_http == "200":
        check("요약 200", c == 200 and s.get("model") == want_model, f"{c} model={s.get('model')}")
    else:
        check(f"요약 실패 {sum_http} {sum_code}", got == (int(sum_http), sum_code), f"{c} {s}")
        check("요약 실패 시 기존 요약 유지(D-41)", after.get("summary") == before.get("summary") and before.get("summary"),
              f"같음={after.get('summary') == before.get('summary')}")
    lines.append(f"소계 {label}: PASS {res['PASS']} / FAIL {res['FAIL']}")
    with open(out, "a", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
