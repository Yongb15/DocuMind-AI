"""평가셋 사전 대조: questions.csv의 gold_chunk·reference_quote를 실제 저장 Chunk와 비교한다.

AI를 호출하지 않는다. DB는 조회(SELECT)한 결과 파일만 읽는다.

입력
  1) questions.csv
  2) Chunk 덤프 파일: QaDbCheck로 아래 SELECT를 실행한 출력
     SELECT document_id AS d, id AS cid, sequence AS s, page AS p, paragraph AS g,
            REPLACE(REPLACE(text, CHAR(13), '<CR>'), CHAR(10), '<LF>') AS t
     FROM chunk WHERE document_id IN (...) ORDER BY document_id, sequence
  3) 문서 매핑: "DOC-A=4,DOC-B=20,DOC-C=3,DOC-D=21"
출력: 결과 파일(UTF-8)

판정 (D-35와 같이 양쪽 모든 공백·줄바꿈을 제거한 뒤 포함 여부로 비교)
  PASS  : gold_chunk 위치의 Chunk가 존재하고 reference_quote가 그 Chunk 원문에 있음
  FAIL  : 위치에 Chunk가 없거나, 인용문이 그 Chunk에 없음(다른 Chunk에 있으면 함께 표시)
  INFO  : 문서 밖 질문(NONE/ZERO 등 gold 없음) — 필수 사실 항목이 문서 Chunk에 나오는지 참고 표시
"""
import csv
import re
import sys

ROW = re.compile(r"^QA-DB \{d=(\d+), cid=(\d+), s=(\d+), p=(\w+), g=(\w+), t=(.*)\}$")


def norm(s):
    return re.sub(r"\s+", "", s.replace("<CR>", "").replace("<LF>", ""))


def load_chunks(path):
    chunks = []
    with open(path, encoding="utf-8") as f:
        for line in f:
            m = ROW.match(line.rstrip("\n"))
            if not m:
                continue
            d, cid, s, p, g, t = m.groups()
            chunks.append({
                "doc": int(d), "cid": int(cid), "seq": int(s),
                "page": None if p == "null" else int(p),
                "para": None if g == "null" else int(g),
                "text": t, "norm": norm(t),
            })
    return chunks


def where(c):
    return f"p.{c['page']}" if c["page"] is not None else f"문단 {c['para']}"


def parse_gold(gold):
    """'p.2', '문단 3', 'p.1, p.2' 등 → [('page', 2), ...]"""
    out = []
    for m in re.finditer(r"p\.\s*(\d+)|문단\s*(\d+)", gold):
        out.append(("page", int(m.group(1))) if m.group(1) else ("para", int(m.group(2))))
    return out


def main():
    qcsv, dump, mapping, result = sys.argv[1:5]
    docs = dict((k, int(v)) for k, v in (x.split("=") for x in mapping.split(",")))
    chunks = load_chunks(dump)
    rows = list(csv.DictReader(open(qcsv, encoding="utf-8-sig")))
    lines, npass, nfail, ninfo = [], 0, 0, 0
    for r in rows:
        qid, doc, gold, quote = r["id"], r["document"], r["gold_chunk"].strip(), r["reference_quote"].strip()
        locs = parse_gold(gold)
        doc_id = docs.get(doc)
        dchunks = [c for c in chunks if c["doc"] == doc_id]
        facts = [f.strip() for f in r["required_facts"].split(";") if f.strip() and f.strip() != "—"]
        if not locs:
            hits = []
            for f in facts:
                nf = norm(f)
                in_docs = sorted({c["doc"] for c in chunks if nf and nf in c["norm"]})
                hits.append(f"{f}→{in_docs if in_docs else '없음'}")
            lines.append(f"INFO | {qid} | {r['type']} | {doc} | gold 없음 | 필수사실 출현: {'; '.join(hits) or '-'}")
            ninfo += 1
            continue
        gold_chunks = [c for c in dchunks
                       if any((k == "page" and c["page"] == n) or (k == "para" and c["para"] == n) for k, n in locs)]
        nq = norm(quote)
        found_all = [c for c in dchunks if nq and nq in c["norm"]]
        ok_gold = [c for c in gold_chunks if nq and nq in c["norm"]]
        fact_miss = [f for f in facts if not any(norm(f) in c["norm"] for c in gold_chunks)]
        detail = (f"gold={gold} 실제Chunk={[(c['cid'], where(c)) for c in gold_chunks]} "
                  f"인용문있는Chunk={[(c['cid'], where(c)) for c in found_all]}")
        if fact_miss:
            detail += f" | gold Chunk에 없는 필수사실: {fact_miss}"
        if gold_chunks and ok_gold:
            lines.append(f"PASS | {qid} | {r['type']} | {doc}(id {doc_id}) | {detail}")
            npass += 1
        else:
            lines.append(f"FAIL | {qid} | {r['type']} | {doc}(id {doc_id}) | {detail} | quote={quote}")
            nfail += 1
    lines.append(f"합계 PASS {npass} / FAIL {nfail} / INFO {ninfo} (문항 {len(rows)}, Chunk {len(chunks)})")
    with open(result, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
