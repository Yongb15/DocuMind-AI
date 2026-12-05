"""QA-009 F-05 질의 이력 API 점검 (Mock normal 서버 기준).

사용: python f05_history.py <base_url> <결과파일> <DOC-A id> <INVALID qid> <AI_ERROR qid> <NO_EVIDENCE(AI 호출) qid>
  기존 질문 id는 QA-008에서 만든 이력이다(RUN_INFO 참고). 새 질문 2건을 만들어 POST 응답과 상세 응답을 비교한다.
  검색 0건 질문에는 전각 접두사 ［ＱＡ］를 쓴다(반각 [QA]의 "qa" 토큰은 문서 머리말과 일치해 검색에 걸림).
  createdAt은 POST가 100ns, DB 저장값이 µs 정밀도라 µs로 반올림해 비교한다(관찰 사항으로 따로 기록).
"""
import json
import sys
from datetime import datetime, timedelta
import urllib.error
import urllib.parse
import urllib.request


def call(base, method, path, body=None):
    data = json.dumps(body, ensure_ascii=False).encode("utf-8") if body is not None else None
    req = urllib.request.Request(base + path, data=data, method=method,
                                 headers={"Content-Type": "application/json; charset=utf-8"})
    try:
        with urllib.request.urlopen(req, timeout=30) as res:
            return res.status, json.loads(res.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        text = e.read().decode("utf-8")
        try:
            return e.code, json.loads(text)
        except ValueError:
            return e.code, text


def same_time(a, b):
    def parse(x):
        head, _, frac = x.partition(".")
        frac = (frac + "000000000")[:9]
        return datetime.fromisoformat(head), int(frac)
    (ha, na), (hb, nb) = parse(a), parse(b)
    return ha == hb and abs(na - nb) <= 500


def main():
    base, out = sys.argv[1], sys.argv[2]
    doc_a, q_invalid, q_error, q_noev = (int(x) for x in sys.argv[3:7])
    lines, res = [], {"PASS": 0, "FAIL": 0}

    def check(tc, name, ok, detail=""):
        k = "PASS" if ok else "FAIL"
        res[k] += 1
        lines.append(f"{k} | {tc} | {name} | {detail}")

    # 새 질문 2건 → 상세가 POST 응답과 같은 형식·값인지
    c1, p1 = call(base, "POST", "/api/questions", {"question": "[QA] 대출 기간을 연장할 수 있나요?", "documentId": doc_a})
    c2, p2 = call(base, "POST", "/api/questions", {"question": "［ＱＡ］ 우주정거장 발사 일정"})
    for tc, p in (("TC-F05-01", p1), ("TC-F05-01", p2)):
        c, d = call(base, "GET", f"/api/questions/{p['questionId']}")
        diff = [k for k in p if isinstance(d, dict) and d.get(k) != p.get(k)]
        time_note = ""
        if diff == ["createdAt"] and same_time(p["createdAt"], d["createdAt"]):
            diff, time_note = [], f" (createdAt 정밀도만 다름: POST {p['createdAt']} / 상세 {d['createdAt']})"
        check(tc, f"상세 == POST 응답 (qid {p['questionId']}, {p['status']})", c == 200 and set(d) == set(p) and not diff,
              f"{c} 다른 키={diff}{time_note}")
    lines.append(f"INFO | 새 질문 | qid {p1['questionId']} {p1['status']} / qid {p2['questionId']} {p2['status']} model={p2.get('model')}")

    # 목록 기본값·정렬·최신 질문
    c, L = call(base, "GET", "/api/questions")
    items = L.get("items", []) if isinstance(L, dict) else []
    check("TC-F05-01", "목록 기본 200, size 20", c == 200 and L.get("size") == 20 and len(items) <= 20, f"{c} size={L.get('size')} total={L.get('totalElements')}")
    keys = [(i["createdAt"], i["id"]) for i in items]
    check("TC-F05-01", "최신순(createdAt desc, id desc)", keys == sorted(keys, reverse=True), f"첫 3개 id={[i['id'] for i in items[:3]]}")
    check("TC-F05-01", "방금 만든 질문이 맨 앞", [i["id"] for i in items[:2]] == [p2["questionId"], p1["questionId"]])
    first = {i["id"]: i for i in items}
    i2 = first.get(p2["questionId"], {})
    check("TC-F05-01", "전체 범위 질문: documentId·documentTitle null, AI 미호출 model null",
          i2.get("documentId") is None and i2.get("documentTitle") is None and i2.get("model") is None and i2.get("status") == "NO_EVIDENCE", str(i2))
    i1 = first.get(p1["questionId"], {})
    check("TC-F05-01", "문서 범위 질문: 문서명·model 표시", i1.get("documentId") == doc_a and i1.get("documentTitle") and i1.get("model") == "mock", str(i1))
    check("TC-F05-01", "목록 항목 필드", set(i1) == {"id", "question", "status", "documentId", "documentTitle", "model", "createdAt"}, str(sorted(i1)))

    # 전체 이력에서 상태 4종 확인 (size 100으로 전 페이지 순회)
    seen, ids, page = {}, [], 0
    while True:
        c, P = call(base, "GET", f"/api/questions?size=100&page={page}")
        for i in P["items"]:
            seen[i["status"]] = seen.get(i["status"], 0) + 1
            ids.append(i["id"])
        if page + 1 >= P["totalPages"]:
            break
        page += 1
    check("TC-F05-02", "상태 4종 모두 이력에 있음(D-36)", set(seen) == {"VERIFIED", "NO_EVIDENCE", "INVALID_EVIDENCE", "AI_ERROR"}, str(seen))
    check("TC-F05-02", "전 페이지 합 = totalElements, 중복 없음", len(ids) == P["totalElements"] == len(set(ids)), f"{len(ids)} / {P['totalElements']}")

    # 비VERIFIED 상세: 안내 문구만
    for qid, st in ((q_invalid, "INVALID_EVIDENCE"), (q_error, "AI_ERROR"), (q_noev, "NO_EVIDENCE")):
        c, d = call(base, "GET", f"/api/questions/{qid}")
        check("TC-F05-02", f"상세 qid {qid} {st}: 본문·근거 숨김, 안내 문구",
              c == 200 and d.get("status") == st and not d.get("answerText") and d.get("evidences") == [] and d.get("displayText"),
              f"{c} display={d.get('displayText')!r} aiGenerated={d.get('aiGenerated')}")

    # 문서 필터
    c, F = call(base, "GET", f"/api/questions?documentId={doc_a}&size=100")
    check("TC-F05-01", f"문서 필터 documentId={doc_a}: 모두 해당 문서", c == 200 and F["items"] and all(i["documentId"] == doc_a for i in F["items"]),
          f"{c} total={F.get('totalElements')}")
    c, F = call(base, "GET", "/api/questions?documentId=99999999")
    check("TC-F05-E01", "없는 documentId 필터 → 200 빈 목록", c == 200 and F.get("items") == [] and F.get("totalElements") == 0, f"{c}")

    # 페이지 경계 (D-79b)
    for q, want, name in [("size=100000", 200, "size 100000 → 100"), ("size=0", 400, "size 0"), ("size=x", 400, "size 문자"),
                          ("page=-1", 400, "page -1"), ("page=abc", 400, "page 문자"), ("documentId=abc", 400, "documentId 문자"),
                          ("page=999999", 200, "마지막 다음 페이지 → 빈 목록")]:
        c, R = call(base, "GET", "/api/questions?" + q)
        ok = c == want
        if q == "size=100000":
            ok = ok and R.get("size") == 100
        if q == "page=999999":
            ok = ok and R.get("items") == []
        check("TC-F05-E02", name, ok, f"{c} {R.get('code') if isinstance(R, dict) else ''} size={R.get('size') if isinstance(R, dict) else ''}")

    # 상세 오류
    c, R = call(base, "GET", "/api/questions/99999999")
    check("TC-F05-E01", "없는 질문 id → 404 QUESTION_NOT_FOUND", c == 404 and R.get("code") == "QUESTION_NOT_FOUND", f"{c} {R}")
    c, R = call(base, "GET", "/api/questions/abc")
    check("TC-F05-E01", "질문 id 문자 → 400", c == 400, f"{c} {R.get('code') if isinstance(R, dict) else R}")

    lines.append(f"합계 PASS {res['PASS']} / FAIL {res['FAIL']}")
    with open(out, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
