"""CODE-005 KeywordSearchStrategy(PR #10, dbb768d)의 토큰화·점수·정렬을 그대로 옮긴 사전 점검용 재현 스크립트.

목적: 평가셋 질문마다 현재 검색이 상위 5개에 정답 Chunk(gold)를 넣는지 미리 본다. AI를 호출하지 않는다.
주의: 재현이므로 앱 동작과 다를 수 있다. 앱 API로 1순위 조각이 같은지 대조한 문항만 "API 일치"로 표시한다.

사용: python search_replica.py <questions.csv> <Chunk 덤프> <문서 매핑> <대상 문서 id 목록|all> <결과파일>
  Chunk 덤프 형식은 check_gold_chunks.py와 같다.
"""
import csv
import re
import sys

from check_gold_chunks import load_chunks, parse_gold, where

MIN_TOKEN_LENGTH = 2
TOP_K = 5
SUFFIXES = ["인가요", "입니까", "하나요", "에서", "에게", "으로", "나요", "까요", "해요",
            "은", "는", "이", "가", "을", "를", "에", "의", "와", "과", "로", "도", "만"]
SPLIT = re.compile(r"[\W_]+")


def strip_suffix(word):
    for s in SUFFIXES:
        if word.endswith(s) and len(word) - len(s) >= MIN_TOKEN_LENGTH:
            return word[: len(word) - len(s)]
    return word


def tokenize(text):
    tokens = []
    for w in SPLIT.split(text.lower()):
        t = strip_suffix(w)
        if len(t) >= MIN_TOKEN_LENGTH and t not in tokens:
            tokens.append(t)
    return tokens


def search(query, chunks, top_k=TOP_K):
    tokens = tokenize(query)
    scored = []
    for c in chunks:
        text = c["text"].replace("<CR>", "\r").replace("<LF>", "\n").lower()
        score = sum(text.count(t) for t in tokens)
        if score > 0:
            scored.append((score, c))
    scored.sort(key=lambda x: (-x[0], x[1]["doc"], x[1]["seq"]))
    return tokens, scored[:top_k]


def main():
    qcsv, dump, mapping, scope, result = sys.argv[1:6]
    docs = dict((k, int(v)) for k, v in (x.split("=") for x in mapping.split(",")))
    chunks = load_chunks(dump)
    if scope != "all":
        ids = {int(x) for x in scope.split(",")}
        chunks = [c for c in chunks if c["doc"] in ids]
    rows = list(csv.DictReader(open(qcsv, encoding="utf-8-sig")))
    lines = [f"# 범위: 문서 {sorted({c['doc'] for c in chunks})} (Chunk {len(chunks)}개), 전체 범위 질문(documentId 없음)"]
    in_top5 = top1 = total = 0
    for r in rows:
        tokens, top = search(r["question"], chunks)
        shown = [(c["cid"], c["doc"], where(c), s) for s, c in top]
        locs = parse_gold(r["gold_chunk"])
        gold_doc = docs.get(r["document"])
        mark = ""
        if locs and gold_doc:
            total += 1
            ranks = [i + 1 for i, (s, c) in enumerate(top) if c["doc"] == gold_doc and any(
                (k == "page" and c["page"] == n) or (k == "para" and c["para"] == n) for k, n in locs)]
            if ranks:
                in_top5 += 1
                top1 += ranks[0] == 1
                mark = f"gold {r['gold_chunk']} 순위 {ranks[0]}"
            else:
                mark = f"gold {r['gold_chunk']} 상위5 밖"
        else:
            mark = "gold 없음" + (" / 검색 0건 → AI 미호출" if not top else f" / 검색 {len(top)}건 → AI 호출")
        lines.append(f"{r['id']} | {r['type']} | {r['document']} | 토큰 {tokens} | {mark} | 상위 {shown}")
    lines.append(f"합계: gold 있는 {total}문항 중 상위5 포함 {in_top5}, 1순위 {top1}")
    with open(result, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
