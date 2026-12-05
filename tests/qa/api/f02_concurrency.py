"""QA-015 DEF-005 재검증: 요약이 없는 새 문서에 요약 생성 요청을 동시에 보낸다 (PR #28, D-98).

사용: python f02_concurrency.py <base_url> <결과파일> <라운드 수> <동시 요청 수>
  라운드마다 "[QA] 동시 요약 N" TXT 문서를 새로 올려(요약 없음 보장) 스레드 여러 개로 같은 순간에 POST한다.
  기대: 500 0건. 응답은 200 또는 409 SUMMARY_IN_PROGRESS. summary 행 수는 DB SELECT로 따로 확인한다.
"""
import collections
import os
import sys
import threading

sys.path.insert(0, os.path.dirname(__file__))
from f01_title_def003 import send  # noqa: E402

BODY = "[QA] 동시 요약 점검용 가상 문서입니다.\n\n출장 신청은 2일 전까지 전자결재로 한다.\n\n숙박비는 1박 7만 원 한도다.".encode("utf-8")


def upload(base, title):
    b = "----qa015"
    data = (f'--{b}\r\nContent-Disposition: form-data; name="title"\r\n\r\n'.encode() + title.encode("utf-8") + b"\r\n"
            + f'--{b}\r\nContent-Disposition: form-data; name="file"; filename="qa015.txt"\r\nContent-Type: text/plain\r\n\r\n'.encode()
            + BODY + f"\r\n--{b}--\r\n".encode())
    return send(base, "POST", "/api/documents", data, f"multipart/form-data; boundary={b}")


def main():
    base, out, rounds, n = sys.argv[1], sys.argv[2], int(sys.argv[3]), int(sys.argv[4])
    lines, total, docs, msgs = [], collections.Counter(), [], set()
    for r in range(1, rounds + 1):
        c, d = upload(base, f"[QA] 동시 요약 {n}x{r}")
        doc = d["id"]
        docs.append(doc)
        barrier, res = threading.Barrier(n), []

        def go():
            barrier.wait()
            res.append(send(base, "POST", f"/api/documents/{doc}/summary", b"", "application/json"))

        ts = [threading.Thread(target=go) for _ in range(n)]
        [t.start() for t in ts]
        [t.join() for t in ts]
        codes = collections.Counter(code for code, _ in res)
        total.update(codes)
        for code, body in res:
            if code != 200:
                msgs.add((code, body.get("code") if isinstance(body, dict) else None,
                          body.get("message") if isinstance(body, dict) else str(body)[:100]))
        c, det = send(base, "GET", f"/api/documents/{doc}", None, "application/json")
        lines.append(f"라운드 {r} 문서 {doc}: 응답 {dict(codes)} / 상세 summary 있음={bool(det.get('summary'))} model={(det.get('summary') or {}).get('model')}")
    ok = total.get(500, 0) == 0 and set(total) <= {200, 409}
    lines.append(f"{'PASS' if ok else 'FAIL'} | DEF-005 | 동시 {n}건 x {rounds}라운드: 500 없음, 200/409만 | 합계 {dict(total)}")
    for m in sorted(msgs, key=str):
        lines.append(f"INFO | 200 이외 응답 | {m}")
    lines.append(f"QA 생성 문서 id: {docs}")
    with open(out, "a", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
