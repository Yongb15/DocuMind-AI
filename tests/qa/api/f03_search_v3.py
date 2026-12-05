"""QA-016 FIX-003(D-99) 검색 대조 (PR #35, Mock normal, 정확도 측정 아님).

사용: python f03_search_v3.py <base_url> <questions.csv> <결과파일>
  비교 기준 Chunk는 실행 시점에 API(GET /api/documents, /api/documents/{id})로 모두 받아 쓴다(공유 DB가 계속 바뀌므로).
  Mock normal은 검색 1순위 Chunk를 인용하므로 evidences[0]을 API 1순위로 보고 재현 v3와 비교한다.
"""
import csv
import json
import os
import sys
import urllib.request

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "eval"))
sys.path.insert(0, os.path.dirname(__file__))
import search_replica as sr  # noqa: E402
from f03_qna import post  # noqa: E402

P = "［ＱＡ］ "


def get(base, path):
    return json.loads(urllib.request.urlopen(base + path, timeout=30).read().decode("utf-8"))


def main():
    base, qcsv, out = sys.argv[1:4]
    chunks = []
    page, ids = 0, []
    while True:
        r = get(base, f"/api/documents?size=100&page={page}")
        ids += [i["id"] for i in r["items"]]
        page += 1
        if page >= r.get("totalPages", 1):
            break
    for d in ids:
        for c in get(base, f"/api/documents/{d}")["chunks"]:
            chunks.append({"cid": c["id"], "doc": d, "seq": c["sequence"], "text": c["text"],
                           "page": c.get("page"), "para": c.get("paragraph")})
    lines, res = [f"# 비교 Chunk {len(chunks)}개 / 문서 {len(ids)}개 (API에서 받음)"], {"PASS": 0, "FAIL": 0}

    def check(tc, name, ok, detail):
        k = "PASS" if ok else "FAIL"
        res[k] += 1
        lines.append(f"{k} | {tc} | {name} | {detail}")

    def top(rule, q, doc=None):
        sr.RULE = rule
        return [c["cid"] for _, c in sr.search(q, [c for c in chunks if doc is None or c["doc"] == doc])[1]]

    def where_of(cid):
        c = next(x for x in chunks if x["cid"] == cid)
        return f"doc{c['doc']} " + (f"p.{c['page']}" if c["page"] else f"문단 {c['para']}")

    # 1) DEF-006 재현 질문: 샘플 PDF(문서 37·39) 범위
    q = "화학물질이 피부에 닿으면 어떻게 하나요?"
    for doc in (37, 39):
        c, r = post(base, {"question": P + q, "documentId": doc})
        ev = (r.get("evidences") or [{}])[0]
        check("DEF-006", f"'{q}'(문서 {doc}) → 3쪽 인용", c == 201 and r.get("status") == "VERIFIED" and ev.get("page") == 3,
              f"{c} qid={r.get('questionId')} page={ev.get('page')} | v2 {[where_of(x) for x in top('v2', q, doc)]} | v3 {[where_of(x) for x in top('v3', q, doc)]}")

    # 2) 알려진 한계(낱말 경계를 넘는 일치): 공백을 지우면 "출장 비용"류가 "장비"와 맞을 수 있다
    for doc in (35, 34, 36, 37, 38):
        hits = [where_of(x) for x in top("v3", "장비", doc)]
        if hits:
            lines.append(f"INFO | D-99 한계 | 토큰 '장비'가 문서 {doc}에서 v3로만 일치 | v2 {top('v2', '장비', doc)} / v3 {hits}")
    q = "장비가 고장 나면 누구에게 알려야 하나요?"
    c, r = post(base, {"question": P + q, "documentId": 35})
    lines.append(f"INFO | D-99 한계 | 출장여비 문서(35)에 '{q}' | {c} qid={r.get('questionId')} {r.get('status')} "
                 f"근거 {[(e.get('paragraph'), e['quote'][:30]) for e in r.get('evidences') or []]} | v2 {top('v2', q, 35)} v3 {top('v3', q, 35)}")

    # 3) 평가셋 원문 질문(전체 범위): API 1순위 = 재현 v3 1순위
    changed = 0
    for row in csv.DictReader(open(qcsv, encoding="utf-8-sig")):
        q = row["question"]
        want, old = top("v3", q), top("v2", q)
        changed += want[:1] != old[:1]
        c, r = post(base, {"question": P + q})
        got = [e["chunkId"] for e in (r.get("evidences") or [])][:1]
        ok = (r.get("status") == "NO_EVIDENCE" and r.get("model") is None) if not want else got == want[:1]
        check("회귀", f"{row['id']} API 1순위 = 재현 v3 1순위", c == 201 and ok,
              f"{c} qid={r.get('questionId')} {r.get('status')} API {got} | v3 {want[:5]} | v2 {old[:5]}")
    lines.append(f"INFO | 전체 범위에서 v2→v3 1순위가 바뀐 평가 질문 수: {changed}")
    lines.append(f"합계: PASS {res['PASS']} / FAIL {res['FAIL']}")
    with open(out, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
