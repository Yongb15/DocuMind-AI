"""QA F-01 저장 내용 검증 (TC-F01-01~03, D-22, D-77, DOC-001 관찰).
사용: python -I f01_verify.py <저장소 루트> <DOC-C id> <DOC-A id> <long_paragraph id> <결과파일> [BASE_URL]
"""
import json, re, sys, urllib.request

root, id_c, id_a, id_l, out = sys.argv[1:6]
base = sys.argv[6] if len(sys.argv) > 6 else "http://localhost:8080"
lines = []
def log(s): lines.append(s)
def get(i): return json.load(urllib.request.urlopen(f"{base}/api/documents/{i}"))
def paragraphs(path):
    t = open(path, encoding="utf-8-sig").read().replace("\r\n", "\n")
    blocks, cur = [], []
    for ln in t.split("\n"):
        if ln.strip(" \t\u3000") == "":
            if cur: blocks.append("\n".join(cur)); cur = []
        else:
            cur.append(ln)
    if cur: blocks.append("\n".join(cur))
    return blocks

def check(name, cond, detail=""):
    log(f"{'PASS' if cond else 'FAIL'} | {name} | {detail}")

# TC-F01-01 DOC-C
d = get(id_c); ch = d["chunks"]
src = paragraphs(f"{root}/tests/qa/eval/docs/DOC-C_flexwork.txt")
check("F01-01 chunk 수 7", len(ch) == 7, f"{len(ch)}")
check("F01-01 paragraph 1..7", [c["paragraph"] for c in ch] == list(range(1, 8)), str([c["paragraph"] for c in ch]))
check("F01-01 page 전부 null", all(c["page"] is None for c in ch))
check("F01-01 sequence 1..7 연속", [c["sequence"] for c in ch] == list(range(1, 8)), str([c["sequence"] for c in ch]))
norm = lambda s: re.sub(r"\s+", "", s)
check("F01-01 문단 원문 일치(공백 무시)", [norm(c["text"]) for c in ch] == [norm(p) for p in src])
check("F01-01 깨진 글자 없음", not any("\ufffd" in c["text"] for c in ch))
log("   keys: " + ", ".join(sorted(ch[0].keys())))

# TC-F01-02 DOC-A
d = get(id_a); ch = d["chunks"]
check("F01-02 chunk 수 3", len(ch) == 3, f"{len(ch)}")
check("F01-02 page 1..3", [c["page"] for c in ch] == [1, 2, 3], str([c["page"] for c in ch]))
check("F01-02 paragraph 전부 null", all(c["paragraph"] is None for c in ch))
check("F01-02 3쪽에 '제8조(전자책)'", "제8조(전자책)" in ch[2]["text"])
check("F01-02 깨진 글자 없음", not any("\ufffd" in c["text"] for c in ch))
check("F01-02 각 chunk 800자 이하", all(len(c["text"]) <= 800 for c in ch), str([len(c["text"]) for c in ch]))
p2 = ch[1]["text"]
m = re.search(r"7\s*일\s*연장", p2)
log(f"   DOC-001 관찰: 2쪽 '7일 연장' 주변 원문 = {m.group(0)!r}" if m else "   DOC-001 관찰: 2쪽에서 '7일 연장' 못 찾음")
for kw in ["매주 월요일", "운영한다"]:
    mm = re.search(r"\s*".join(map(re.escape, kw.replace(" ", ""))), p2 + ch[0]["text"] + ch[2]["text"])
    log(f"   DOC-001 관찰: {kw!r} → {mm.group(0)!r}" if mm else f"   DOC-001 관찰: {kw!r} 없음")

# TC-F01-03 long paragraph
d = get(id_l); ch = d["chunks"]
src = paragraphs(f"{root}/tests/qa/samples/valid/long_paragraph_2000.txt")
p2c = [c for c in ch if c["paragraph"] == 2]
check("F01-03 문단2 chunk 3개", len(p2c) == 3, f"{len(p2c)}")
check("F01-03 문단2 길이 800/800/400", [len(c["text"]) for c in p2c] == [800, 800, 400], str([len(c["text"]) for c in p2c]))
check("F01-03 이어 붙이면 원문 문단2와 같음(오버랩 없음)", "".join(c["text"] for c in p2c) == src[1], f"원문 {len(src[1])}자")
check("F01-03 paragraph 순서", [c["paragraph"] for c in ch] == [1, 2, 2, 2, 3], str([c["paragraph"] for c in ch]))
open(out, "w", encoding="utf-8").write("\n".join(lines) + "\n")
