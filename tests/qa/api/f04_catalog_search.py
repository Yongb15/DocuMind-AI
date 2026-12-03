"""QA F-04 분류·태그·검색 API 시험 (TC-F04-01~04, E01~E06, D-76, D-79b, D-92).

사용: python -I f04_catalog_search.py <결과파일> <DOC-A id> <DOC-B id> <DOC-C id> <한글제목 문서 id> [BASE_URL]
- QA가 만드는 분류·태그 이름은 모두 "[QA] " 접두사를 붙인다(공유 DB에서 CODE 데이터와 구분).
- 문서는 새로 만들지 않고 QA-005에서 등록한 문서를 쓴다.
- 같은 DB에서 다시 실행하면 분류·태그가 이미 있으므로 생성 단계가 409가 된다. 그때는 기존 id를 찾아 쓴다.
"""
import json
import sys
import urllib.error
import urllib.parse
import urllib.request

out, DOC_A, DOC_B, DOC_C, DOC_KO = sys.argv[1], *map(int, sys.argv[2:6])
BASE = sys.argv[6] if len(sys.argv) > 6 else "http://localhost:8080"
lines = []
results = {"PASS": 0, "FAIL": 0}


def call(method, path, body=None):
    data = None if body is None else json.dumps(body).encode("utf-8")
    req = urllib.request.Request(BASE + path, data=data, method=method)
    if data is not None:
        req.add_header("Content-Type", "application/json")
    try:
        with urllib.request.urlopen(req) as r:
            raw = r.read().decode("utf-8")
            return r.status, (json.loads(raw) if raw else None)
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8")
        try:
            return e.code, json.loads(raw)
        except ValueError:
            return e.code, raw[:200]


def check(tc, name, cond, detail=""):
    key = "PASS" if cond else "FAIL"
    results[key] += 1
    lines.append(f"{key} | {tc} | {name} | {detail}")


def search(**params):
    q = urllib.parse.urlencode(params)
    return call("GET", "/api/documents?" + q)


def ids(body):
    return [it["id"] for it in body["items"]] if isinstance(body, dict) and "items" in body else body


def detail(doc_id):
    return call("GET", f"/api/documents/{doc_id}")[1]


def ensure(kind, name):
    s, b = call("POST", f"/api/{kind}", {"name": name})
    if s == 201:
        return b["id"], s
    s2, lst = call("GET", f"/api/{kind}")
    return next(x["id"] for x in lst if x["name"] == name), s


# ---------- 분류·태그 등록 ----------
cat_rule, s1 = ensure("categories", "[QA] 규정")
cat_manual, s2 = ensure("categories", "[QA] 매뉴얼")
check("TC-F04-01", "분류 2개 등록 201", s1 == 201 and s2 == 201, f"{s1},{s2} (재실행이면 409)")
tag_lib, s3 = ensure("tags", "[QA] 도서관")
tag_loan, s4 = ensure("tags", "[QA] 대출")
check("TC-F04-02", "태그 2개 등록 201", s3 == 201 and s4 == 201, f"{s3},{s4}")

# 중복 (대소문자·앞뒤 공백 무시)
for nm in ["[QA] 규정", " [qa] 규정 "]:
    s, b = call("POST", "/api/categories", {"name": nm})
    check("TC-F04-E02", f"분류 중복 {nm!r} → 409 CATEGORY_DUPLICATE", s == 409 and b.get("code") == "CATEGORY_DUPLICATE", f"{s} {b}")
s, b = call("POST", "/api/tags", {"name": "[qa] 대출"})
check("TC-F04-E02", "태그 중복(대소문자) → 409 TAG_DUPLICATE", s == 409 and b.get("code") == "TAG_DUPLICATE", f"{s} {b}")

# 이름 경계 (D-92: trim 후 1~50자)
for nm, exp in [("", 400), ("   ", 400), ("[QA] " + "가" * 46, 400)]:  # 51자
    s, b = call("POST", "/api/categories", {"name": nm})
    check("TC-F04-E04", f"분류 이름 {len(nm)}자 {nm[:8]!r}… → {exp}", s == exp, f"{s} {b}")
s, b = call("POST", "/api/categories", {"name": "[QA] " + "나" * 45})  # 50자
check("TC-F04-E04", "분류 이름 정확히 50자 → 201(재실행이면 409)", s in (201, 409), f"{s}")
s, b = call("POST", "/api/tags", {})
check("TC-F04-E04", "태그 name 누락 → 400", s == 400, f"{s} {b}")

# ---------- TC-F04-01 분류 지정·변경·해제 ----------
s, _ = call("PATCH", f"/api/documents/{DOC_A}/metadata", {"categoryId": cat_rule, "tagIds": []})
d = detail(DOC_A)
check("TC-F04-01", "DOC-A 분류=규정", s == 200 and d["category"] and d["category"]["id"] == cat_rule, f"{s} {d['category']}")
s, _ = call("PATCH", f"/api/documents/{DOC_A}/metadata", {"categoryId": cat_manual, "tagIds": []})
check("TC-F04-01", "DOC-A 분류 변경=매뉴얼", detail(DOC_A)["category"]["id"] == cat_manual, f"{s}")
s, _ = call("PATCH", f"/api/documents/{DOC_A}/metadata", {"categoryId": None, "tagIds": []})
check("TC-F04-01", "DOC-A 분류 해제(null)", s == 200 and detail(DOC_A)["category"] is None, f"{s}")

# ---------- TC-F04-02 태그 전체 교체 ----------
before_other = detail(DOC_C)["tags"]
call("PATCH", f"/api/documents/{DOC_A}/metadata", {"categoryId": cat_rule, "tagIds": [tag_lib, tag_loan]})
t2 = sorted(t["id"] for t in detail(DOC_A)["tags"])
check("TC-F04-02", "DOC-A 태그 2개", t2 == sorted([tag_lib, tag_loan]), str(t2))
call("PATCH", f"/api/documents/{DOC_A}/metadata", {"categoryId": cat_rule, "tagIds": [tag_loan]})
t1 = [t["id"] for t in detail(DOC_A)["tags"]]
check("TC-F04-02", "교체 후 DOC-A 태그 1개(대출)", t1 == [tag_loan], str(t1))
check("TC-F04-02", "다른 문서(DOC-C) 태그 변화 없음", detail(DOC_C)["tags"] == before_other)
s, b = call("PATCH", f"/api/documents/{DOC_A}/metadata", {"categoryId": cat_rule})
check("TC-F04-02", "tagIds 누락 → 400", s == 400, f"{s} {b}")

# AND 조합용 배치: A=규정+도서관, B=규정+대출, C=매뉴얼+도서관
call("PATCH", f"/api/documents/{DOC_A}/metadata", {"categoryId": cat_rule, "tagIds": [tag_lib]})
call("PATCH", f"/api/documents/{DOC_B}/metadata", {"categoryId": cat_rule, "tagIds": [tag_loan]})
call("PATCH", f"/api/documents/{DOC_C}/metadata", {"categoryId": cat_manual, "tagIds": [tag_lib]})

# ---------- TC-F04-03 키워드(제목) ----------
for kw, exp in [("학생식당", [DOC_KO]), ("library", [DOC_A]), ("LIBRARY", [DOC_A]), ("flexwork", [DOC_C])]:
    s, b = search(keyword=kw, size=100)
    check("TC-F04-03", f"keyword={kw!r}", s == 200 and ids(b) == exp, f"{s} {ids(b)}")

# ---------- TC-F04-04 AND ----------
for params, exp in [
    ({"categoryId": cat_rule}, {DOC_A, DOC_B}),
    ({"tagId": tag_lib}, {DOC_A, DOC_C}),
    ({"categoryId": cat_rule, "tagId": tag_lib}, {DOC_A}),
    ({"categoryId": cat_manual, "tagId": tag_loan}, set()),
    ({"keyword": "DOC-", "tagId": tag_lib}, {DOC_A, DOC_C}),
    ({"keyword": "lab", "categoryId": cat_rule, "tagId": tag_loan}, {DOC_B}),
]:
    s, b = search(size=100, **params)
    check("TC-F04-04", f"AND {params}", s == 200 and set(ids(b)) == exp, f"{s} {ids(b)}")

# ---------- TC-F04-E01 결과 없음 ----------
s, b = search(keyword="우주정거장")
check("TC-F04-E01", "결과 없음 200 + 빈 목록", s == 200 and b["items"] == [] and b["totalElements"] == 0, f"{s} total={b.get('totalElements')}")

# ---------- TC-F04-E04 특수문자 ----------
s, allb = search(size=100)
all_docs = []
page = 0
while True:
    s, b = search(size=100, page=page)
    all_docs += b["items"]
    page += 1
    if page >= b["totalPages"]:
        break
titles = {d["id"]: d["title"] for d in all_docs}
lines.append(f"   전체 문서 {len(titles)}건 (totalElements={allb['totalElements']})")
for kw in ["%", "_", "\\", "' OR 1=1 --", "%' OR '1'='1", "[QA]"]:
    exp = {i for i, t in titles.items() if kw.lower() in t.lower()}
    s, b = search(keyword=kw, size=100)
    got = set(ids(b)) if s == 200 else None
    check("TC-F04-E04", f"특수문자 keyword={kw!r} → 문자 그대로", s == 200 and got == exp, f"{s} 기대 {sorted(exp)} 실제 {sorted(got) if got is not None else b}")

# 정렬: 최신 업로드순
created = [d["createdAt"] for d in all_docs]
check("TC-F04-03", "기본 정렬 createdAt 내림차순", created == sorted(created, reverse=True))

# ---------- 페이지 (D-79b) ----------
s, b = search(size=100000)
check("D-79b", "size=100000 → size 100", s == 200 and b["size"] == 100, f"{s} size={b.get('size')}")
for p in [{"page": -1}, {"page": "abc"}, {"size": 0}, {"size": "x"}]:
    s, b = search(**p)
    check("D-79b", f"{p} → 400", s == 400, f"{s} {b}")
s, b = search(size=1, page=1)
check("D-79b", "size=1&page=1 → 1건, 두 번째 최신 문서", s == 200 and len(b["items"]) == 1 and b["items"][0]["id"] == all_docs[1]["id"], f"{s}")

# ---------- TC-F04-E05 없는 분류·태그 ----------
before = detail(DOC_A)
s, b = call("PATCH", f"/api/documents/{DOC_A}/metadata", {"categoryId": 999999, "tagIds": [tag_lib]})
after = detail(DOC_A)
check("TC-F04-E05", "없는 categoryId → 404 CATEGORY_NOT_FOUND, 기존 유지", s == 404 and b.get("code") == "CATEGORY_NOT_FOUND" and after["category"] == before["category"] and after["tags"] == before["tags"], f"{s} {b}")
s, b = call("PATCH", f"/api/documents/{DOC_A}/metadata", {"categoryId": cat_manual, "tagIds": [999999]})
after = detail(DOC_A)
check("TC-F04-E05", "없는 tagId → 404 TAG_NOT_FOUND, 분류도 안 바뀜", s == 404 and b.get("code") == "TAG_NOT_FOUND" and after["category"] == before["category"], f"{s} {b} category={after['category']}")

# ---------- TC-F04-E06 없는 문서 ----------
s, b = call("PATCH", "/api/documents/999999/metadata", {"categoryId": None, "tagIds": []})
check("TC-F04-E06", "없는 문서 → 404 DOCUMENT_NOT_FOUND", s == 404 and b.get("code") == "DOCUMENT_NOT_FOUND", f"{s} {b}")

# ---------- TC-F04-E03 해당 없음 (D-76) ----------
for m, body in [("DELETE", None), ("PUT", {"name": "x"}), ("PATCH", {"name": "x"})]:
    s, b = call(m, f"/api/categories/{cat_rule}", body)
    check("TC-F04-E03", f"{m} /api/categories/{{id}} → 4xx(API 없음)", 400 <= s < 500, f"{s} {b}")
names = [c["name"] for c in call("GET", "/api/categories")[1]]
check("TC-F04-E03", "분류 '[QA] 규정' 그대로 존재", "[QA] 규정" in names)
check("TC-F04-01", "분류 목록 이름순", names == sorted(names), str(names))

lines.append(f"합계 PASS {results['PASS']} / FAIL {results['FAIL']}")
lines.append(f"QA 데이터: 분류 {cat_rule}·{cat_manual}, 태그 {tag_lib}·{tag_loan}, 문서 {DOC_A}=규정+도서관, {DOC_B}=규정+대출, {DOC_C}=매뉴얼+도서관")
open(out, "w", encoding="utf-8").write("\n".join(lines) + "\n")
