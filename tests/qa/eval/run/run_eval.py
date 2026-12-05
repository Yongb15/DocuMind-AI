"""NFR-01 정확도 평가 실행기: 평가셋 29문항을 전체 범위(documentId 없음)로 N회 질문하고 원자료를 JSON으로 남긴다.

사용: python run_eval.py <base_url> <questions.csv> <회차 수> <원자료 JSON>
  평가 전용 DB(documind_eval, D-95)에 띄운 서버에서만 실행한다. 채점은 grade_eval.py가 따로 한다.
  응답 시간은 클라이언트에서 잰 왕복 시간(초)이다.
"""
import csv
import json
import sys
import time
import urllib.error
import urllib.request


def post(base, body):
    req = urllib.request.Request(base + "/api/questions", data=json.dumps(body, ensure_ascii=False).encode("utf-8"),
                                 method="POST", headers={"Content-Type": "application/json; charset=utf-8"})
    try:
        with urllib.request.urlopen(req, timeout=300) as res:
            return res.status, json.loads(res.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf-8")


def main():
    base, qcsv, rounds, out = sys.argv[1], sys.argv[2], int(sys.argv[3]), sys.argv[4]
    rows = list(csv.DictReader(open(qcsv, encoding="utf-8-sig")))
    docs = json.loads(urllib.request.urlopen(base + "/api/documents?size=100").read().decode("utf-8"))["items"]
    chunks = {}
    for d in docs:
        for c in json.loads(urllib.request.urlopen(f"{base}/api/documents/{d['id']}").read().decode("utf-8"))["chunks"]:
            chunks[c["id"]] = {"documentId": d["id"], "title": d["title"], "page": c.get("page"),
                               "paragraph": c.get("paragraph"), "text": c["text"]}
    result = {"started": time.strftime("%Y-%m-%d %H:%M:%S"), "documents": [(d["id"], d["title"]) for d in docs],
              "chunks": chunks, "runs": []}
    for n in range(1, rounds + 1):
        for r in rows:
            t0 = time.perf_counter()
            code, body = post(base, {"question": r["question"]})
            sec = round(time.perf_counter() - t0, 2)
            result["runs"].append({"round": n, "id": r["id"], "http": code, "seconds": sec, "response": body})
            st = body.get("status") if isinstance(body, dict) else body
            print(f"{n} {r['id']} {code} {st} {sec}s", flush=True)
        json.dump(result, open(out, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    result["finished"] = time.strftime("%Y-%m-%d %H:%M:%S")
    json.dump(result, open(out, "w", encoding="utf-8"), ensure_ascii=False, indent=1)


if __name__ == "__main__":
    main()
