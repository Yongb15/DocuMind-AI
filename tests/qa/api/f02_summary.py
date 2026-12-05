"""QA-010 F-02 요약·키워드 API 점검 (Mock 기준, 요약 품질 판정 아님).

사용: python f02_summary.py <base_url> <scenario> <결과파일(추가)> <상태파일(JSON)> <DOC-C id> <동시성용 문서 id>
  시나리오 순서: normal → summary-unknown-keyword → exception → timeout → broken-json
  상태파일에는 직전 성공 요약을 저장해, 실패 시나리오에서 기존 요약이 그대로인지(D-41) 비교한다.
"""
import json
import sys
import threading
import urllib.error
import urllib.parse
import urllib.request

UNKNOWN = "원문에없는Mock키워드"


def call(base, method, path):
    req = urllib.request.Request(base + path, data=b"" if method == "POST" else None, method=method)
    try:
        with urllib.request.urlopen(req, timeout=30) as res:
            return res.status, json.loads(res.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        text = e.read().decode("utf-8")
        try:
            return e.code, json.loads(text)
        except ValueError:
            return e.code, text


def search_ids(base, keyword):
    c, r = call(base, "GET", "/api/documents?size=100&keyword=" + urllib.parse.quote(keyword))
    return c, [i["id"] for i in r.get("items", [])]


def main():
    base, sc, out, state_path, doc, doc_conc = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4], int(sys.argv[5]), int(sys.argv[6])
    try:
        state = json.load(open(state_path, encoding="utf-8"))
    except (OSError, ValueError):
        state = {}
    lines, res = [f"## scenario={sc}"], {"PASS": 0, "FAIL": 0}

    def check(tc, name, ok, detail=""):
        k = "PASS" if ok else "FAIL"
        res[k] += 1
        lines.append(f"{k} | {sc} | {tc} | {name} | {detail}")

    c0, before = call(base, "GET", f"/api/documents/{doc}")
    chunks_before = len(before.get("chunks", [])) if isinstance(before, dict) else -1

    if sc in ("normal", "summary-unknown-keyword"):
        c, s = call(base, "POST", f"/api/documents/{doc}/summary")
        kws = s.get("keywords", []) if isinstance(s, dict) else []
        check("TC-F02-01", "요약 생성 200, model=mock, aiGenerated·mock=true", c == 200 and s.get("model") == "mock"
              and s.get("aiGenerated") is True and s.get("mock") is True and s.get("summary") and kws,
              f"{c} 키워드={[(k['keyword'], k['foundInText']) for k in kws]} verified={s.get('verifiedKeywordCount') if isinstance(s, dict) else ''}")
        c, d = call(base, "GET", f"/api/documents/{doc}")
        check("TC-F02-01", "상세의 summary = POST 응답", c == 200 and d.get("summary") == s, f"{c}")
        if sc == "normal":
            check("TC-F02-03", "normal: 키워드 모두 foundInText=true", all(k["foundInText"] for k in kws)
                  and s["verifiedKeywordCount"] == len(kws), f"{s['verifiedKeywordCount']}/{len(kws)}")
            # 재생성(덮어쓰기)은 DB에서 행 수·id를 따로 확인한다
            c, s2 = call(base, "POST", f"/api/documents/{doc}/summary")
            check("TC-F02-04", "재생성 200(덮어쓰기, 행 수는 DB로 확인)", c == 200 and s2 == s, f"{c} 같은 내용={s2 == s}")
            # 요약 키워드 검색(TC-F04-05, D-93): 제목에 없는 키워드로 문서가 걸리는지
            title = d["title"].lower()
            pick = next((k["keyword"] for k in kws if k["keyword"].lower() not in title), None)
            c, ids = search_ids(base, pick)
            check("TC-F04-05", f"요약 키워드 '{pick}'로 검색 → 문서 {doc} 포함(제목에는 없음)", c == 200 and doc in ids, f"{c} {ids}")
            if pick and len(pick) >= 3:
                part = pick[1:-1] if len(pick) > 3 else pick[:2]
                c, ids = search_ids(base, part)
                check("TC-F04-05", f"키워드 부분 일치 '{part}' → 포함", c == 200 and doc in ids, f"{c} {ids}")
            for bad in ("foundInText", "keyword", "true"):
                c, ids = search_ids(base, bad)
                check("TC-F04-05", f"JSON 필드명·값 '{bad}'로는 안 걸림", c == 200 and doc not in ids, f"{c} {ids}")
            c, L = call(base, "GET", "/api/documents?size=100")
            item = next((i for i in L["items"] if i["id"] == doc), {})
            check("TC-F04-05", "목록 hasSummary=true", item.get("hasSummary") is True, str(item.get("hasSummary")))
            # 없는 문서
            c, r = call(base, "POST", "/api/documents/99999999/summary")
            check("TC-F02-E04", "없는 문서 → 404 DOCUMENT_NOT_FOUND", c == 404 and r.get("code") == "DOCUMENT_NOT_FOUND", f"{c} {r}")
            c, r = call(base, "POST", "/api/documents/abc/summary")
            check("TC-F02-E04", "문서 id 문자 → 400", c == 400, f"{c}")
            # 요약이 없는 문서에 동시 2건(행 1개 유지, 500 없음은 DB로도 확인)
            codes = []
            def go():
                codes.append(call(base, "POST", f"/api/documents/{doc_conc}/summary")[0])
            ts = [threading.Thread(target=go) for _ in range(2)]
            [t.start() for t in ts]
            [t.join() for t in ts]
            check("관찰", f"요약 없는 문서 {doc_conc}에 동시 생성 2건", 500 not in codes, f"응답 {sorted(codes)}")
        else:
            unk = [k for k in kws if k["keyword"] == UNKNOWN]
            check("TC-F02-03", "가짜 키워드 foundInText=false, 나머지 true", len(unk) == 1 and not unk[0]["foundInText"]
                  and all(k["foundInText"] for k in kws if k["keyword"] != UNKNOWN)
                  and s["verifiedKeywordCount"] == len(kws) - 1, f"{s['verifiedKeywordCount']}/{len(kws)}")
            c, ids = search_ids(base, UNKNOWN)
            lines.append(f"INFO | {sc} | TC-F04-05 | 원문 미확인 키워드로도 검색되는지 | {c} {ids} (D-93은 저장 키워드 기준)")
        state = {"summary": s}
    else:
        want = {"exception": (502, "AI_ERROR"), "timeout": (504, "AI_TIMEOUT"), "broken-json": (502, "AI_ERROR")}[sc]
        c, r = call(base, "POST", f"/api/documents/{doc}/summary")
        check("TC-F02-E01~E03", f"실패 응답 {want}", (c, r.get("code") if isinstance(r, dict) else None) == want, f"{c} {r}")
        c, d = call(base, "GET", f"/api/documents/{doc}")
        check("TC-F02-E01~E03", "기존 요약 유지(D-41)", c == 200 and d.get("summary") == state.get("summary"),
              f"같음={d.get('summary') == state.get('summary')}")
        check("TC-F02-E01~E03", "문서·Chunk 유지", len(d.get("chunks", [])) == chunks_before > 0, f"chunks {chunks_before} → {len(d.get('chunks', []))}")
    json.dump(state, open(state_path, "w", encoding="utf-8"), ensure_ascii=False)
    lines.append(f"소계 {sc}: PASS {res['PASS']} / FAIL {res['FAIL']}")
    with open(out, "a", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
