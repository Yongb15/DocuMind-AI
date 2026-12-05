"""QA-012 CODE-005a(D-31a) 검색 순위 API 대조 (Mock normal, 정확도 측정 아님).

사용: python f03_search_v2.py <base_url> <questions.csv> <Chunk 덤프> <결과파일>
  Mock normal은 검색 1순위 Chunk를 근거로 인용한다. 그래서 응답 evidences[0].chunkId를 API의 1순위로 보고
  search_replica.py(v2, 같은 범위)의 1순위와 비교한다.
  질문 앞에는 전각 "［ＱＡ］"를 붙인다. 토큰 "ｑａ"는 어느 Chunk에도 없어 IDF가 0이므로 순위를 바꾸지 않는다.
"""
import csv
import sys

sys.path.insert(0, "eval")
sys.path.insert(0, "api")
import search_replica as sr  # noqa: E402
from check_gold_chunks import load_chunks  # noqa: E402
from f03_qna import post  # noqa: E402

P = "［ＱＡ］ "
NO_EVIDENCE_TEXT = "문서에서 찾을 수 없습니다."


def main():
    base, qcsv, dump, out = sys.argv[1:5]
    chunks = load_chunks(dump)
    lines, res = [], {"PASS": 0, "FAIL": 0}

    def check(tc, name, ok, detail):
        k = "PASS" if ok else "FAIL"
        res[k] += 1
        lines.append(f"{k} | {tc} | {name} | {detail}")

    def top(rule, q, doc=None):
        sr.RULE = rule
        scope = [c for c in chunks if doc is None or c["doc"] == doc]
        return [c["cid"] for _, c in sr.search(q, scope)[1]]

    def ask(q, doc=None):
        body = {"question": P + q}
        if doc is not None:
            body["documentId"] = doc
        return post(base, body)

    # 1) 수량 질문: 15일 조항이 1순위인지
    q = "연차는 며칠인가요?"
    c, r = ask(q, 2)
    ev = r.get("evidences") or [{}]
    text = next((x["text"] for x in chunks if x["cid"] == ev[0].get("chunkId")), "")
    check("D-31a-1", f"'{q}'(문서 2) 1순위 = 15일 조항", c == 201 and r.get("status") == "VERIFIED" and "15일" in text,
          f"{c} qid={r.get('questionId')} 1순위 chunk={ev[0].get('chunkId')} | v1 재현 {top('v1', q, 2)} | v2 재현 {top('v2', q, 2)}")

    # 2) 질문어만 있는 질문 → 토큰 0 → AI 미호출
    for q in ["며칠 언제 어디인가요?", "무엇을 어떻게 누구에게 왜?"]:
        c, r = ask(q)
        check("D-31a-2", f"질문어만 '{q}' → NO_EVIDENCE, model null",
              c == 201 and r.get("status") == "NO_EVIDENCE" and r.get("model") is None and not r.get("evidences")
              and r.get("displayText") == NO_EVIDENCE_TEXT,
              f"{c} qid={r.get('questionId')} {r.get('status')} model={r.get('model')} ev={len(r.get('evidences') or [])}")

    # 3) 평가셋 원문 질문(전체 범위): API 1순위 = 재현 v2 1순위
    for row in csv.DictReader(open(qcsv, encoding="utf-8-sig")):
        q = row["question"]
        want = top("v2", q)
        c, r = ask(q)
        got = [e["chunkId"] for e in (r.get("evidences") or [])][:1]
        if not want:
            ok = r.get("status") == "NO_EVIDENCE" and r.get("model") is None
        else:
            ok = got == want[:1]
        check("D-31a-3", f"{row['id']} API 1순위 = 재현 v2 1순위", c == 201 and ok,
              f"{c} qid={r.get('questionId')} {r.get('status')} API {got} | v2 {want[:5]} | v1 {top('v1', q)[:5]}")

    lines.append(f"합계: PASS {res['PASS']} / FAIL {res['FAIL']}")
    with open(out, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
