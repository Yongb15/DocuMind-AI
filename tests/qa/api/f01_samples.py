"""QA-011 samples/ 업로드·위치 표기·README 질문 예시 Mock 질의 (PR #16).

사용: python f01_samples.py <base_url> <samples 폴더> <결과파일>
  제목은 "[QA] 샘플 <파일 이름>"으로 보낸다(공유 DB 규칙). 질문 앞에는 순위에 영향이 없는 전각 "［ＱＡ］"를 붙인다.
  Mock normal은 검색 1순위 Chunk를 인용하므로, 인용 위치가 samples/README의 "원문 근거"와 같은지도 본다.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from f01_title_def003 import send  # noqa: E402
from f03_qna import post  # noqa: E402

P = "［ＱＡ］ "
# 파일, 형식, 기대 위치 수(TXT 문단·PDF 쪽)
FILES = [("연차휴가_운영지침.txt", "TXT", 10), ("출장여비_정산기준.txt", "TXT", 8), ("정보보안_기본수칙.txt", "TXT", 8),
         ("연구실_안전관리_매뉴얼.pdf", "PDF", 3), ("학사일정_수강신청_안내.pdf", "PDF", 2)]
# 문서, 질문, README 근거를 가리키는 원문 표지(위치 확인용)
QUESTIONS = [("연차휴가_운영지침.txt", "연차휴가는 며칠 부여되나요?", "제3조"),
             ("연차휴가_운영지침.txt", "남은 연차는 언제까지 이월해서 쓸 수 있나요?", "제6조"),
             ("출장여비_정산기준.txt", "출장비 정산 기한은?", "5. 정산 기한"),
             ("출장여비_정산기준.txt", "서울 출장 숙박비 한도는 얼마인가요?", "4. 숙박비"),
             ("정보보안_기본수칙.txt", "비밀번호 변경 주기는?", "가. 비밀번호"),
             ("연구실_안전관리_매뉴얼.pdf", "화학물질이 피부에 닿으면 어떻게 하나요?", ("page", 3)),
             ("학사일정_수강신청_안내.pdf", "한 학기 최대 신청 학점은?", ("page", 2)),
             (None, "우주정거장 발사 일정은?", None)]


def upload(base, path, title, ctype):
    b = "----qa011boundary"
    name = os.path.basename(path)
    data = (f'--{b}\r\nContent-Disposition: form-data; name="title"\r\n\r\n'.encode() + title.encode("utf-8") + b"\r\n"
            + f'--{b}\r\nContent-Disposition: form-data; name="file"; filename="'.encode() + name.encode("utf-8")
            + f'"\r\nContent-Type: {ctype}\r\n\r\n'.encode() + open(path, "rb").read() + f"\r\n--{b}--\r\n".encode())
    return send(base, "POST", "/api/documents", data, f"multipart/form-data; boundary={b}")


def main():
    base, folder, out = sys.argv[1:4]
    lines, res, ids, chunks = [], {"PASS": 0, "FAIL": 0}, {}, {}

    def check(tc, name, ok, detail):
        k = "PASS" if ok else "FAIL"
        res[k] += 1
        lines.append(f"{k} | {tc} | {name} | {detail}")

    for fname, ftype, n in FILES:
        stem = fname.rsplit(".", 1)[0]
        c, r = upload(base, os.path.join(folder, fname), f"[QA] 샘플 {stem}",
                      "application/pdf" if ftype == "PDF" else "text/plain")
        ids[fname] = r.get("id") if isinstance(r, dict) else None
        check("QA-011-1", f"{fname} 업로드", c == 201 and r.get("fileType") == ftype and r.get("chunkCount", 0) >= n,
              f"{c} id={ids[fname]} type={r.get('fileType')} chunks={r.get('chunkCount')}" + ("" if c == 201 else f" {r}"))
        c, d = send(base, "GET", f"/api/documents/{ids[fname]}", None, "application/json")
        cs = d.get("chunks", []) if isinstance(d, dict) else []
        chunks[fname] = cs
        key = "page" if ftype == "PDF" else "paragraph"
        locs = sorted({x.get(key) for x in cs})
        other = "paragraph" if ftype == "PDF" else "page"
        check("QA-011-1", f"{fname} 위치 표기({key} 1~{n}, {other} 없음)",
              locs == list(range(1, n + 1)) and all(x.get(other) is None for x in cs),
              f"Chunk {len(cs)}개, {key} {locs}, 첫 Chunk 가상 문서 표기={'가상 문서' in (cs[0]['text'] if cs else '')}")

    for fname, q, mark in QUESTIONS:
        body = {"question": P + q}
        if fname:
            body["documentId"] = ids[fname]
        c, r = post(base, body)
        if fname is None:
            check("QA-011-3", f"(전체) {q} → NO_EVIDENCE·AI 미호출",
                  c == 201 and r.get("status") == "NO_EVIDENCE" and r.get("model") is None,
                  f"{c} qid={r.get('questionId')} {r.get('status')} model={r.get('model')}")
            continue
        ev = (r.get("evidences") or [{}])[0]
        check("QA-011-3", f"{fname} '{q}' → VERIFIED(Mock)", c == 201 and r.get("status") == "VERIFIED",
              f"{c} qid={r.get('questionId')} {r.get('status')} 근거 page={ev.get('page')} 문단={ev.get('paragraph')}")
        text = next((x["text"] for x in chunks[fname] if x.get("id") == ev.get("chunkId")), "")
        ok = ev.get("page") == mark[1] if isinstance(mark, tuple) else mark in text
        lines.append(f"{'INFO' if ok else 'OBS '} | QA-011-3 | 1순위 인용 위치가 README 근거({mark})와 같음 | {ok}"
                     + ("" if ok else f" / 인용 Chunk 앞부분: {text[:60]!r}"))

    lines.append(f"QA 생성 문서 id: {ids}")
    lines.append(f"합계: PASS {res['PASS']} / FAIL {res['FAIL']}")
    with open(out, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
