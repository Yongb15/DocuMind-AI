"""QA-013 DEF-003 재검증(업로드 제목) + tagIds 검증 메시지 (PR #20).

사용: python f01_title_def003.py <base_url> <결과파일>
  title을 보내지 않으면 파일명에서 제목을 만든다. 경로가 섞인 파일명은 마지막 이름만, 확장자만·공백만 남으면 "제목 없음".
  multipart 헤더의 filename은 바이트 그대로 보낸다. 백슬래시는 quoted-string 이스케이프로 해석될 수 있어
  원문 그대로(raw)와 이스케이프(\\)한 경우를 둘 다 보낸다. 서버가 실제로 받은 파일명은 DB(original_file_name)로 확인한다.
  QA 데이터: 파일명에 [QA]를 넣는다. "제목 없음"이 나오는 경우만 [QA]를 넣을 수 없어 id로 기록한다.
"""
import json
import sys
import urllib.error
import urllib.request

BODY = "[QA] DEF-003 재검증용 가상 문서입니다. 업로드 제목 확인에만 씁니다.".encode("utf-8")
BS = "\\"


def send(base, method, path, data, ctype):
    req = urllib.request.Request(base + path, data=data, method=method, headers={"Content-Type": ctype})
    try:
        with urllib.request.urlopen(req, timeout=30) as res:
            return res.status, json.loads(res.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        t = e.read().decode("utf-8")
        try:
            return e.code, json.loads(t)
        except ValueError:
            return e.code, t


def upload(base, header_name, title=None):
    b = "----qa013boundary"
    parts = []
    if title is not None:
        parts.append(f'--{b}\r\nContent-Disposition: form-data; name="title"\r\n\r\n'.encode() + title.encode("utf-8") + b"\r\n")
    parts.append(f'--{b}\r\nContent-Disposition: form-data; name="file"; filename="'.encode() + header_name.encode("utf-8")
                 + b'"\r\nContent-Type: text/plain\r\n\r\n' + BODY + b"\r\n")
    data = b"".join(parts) + f"--{b}--\r\n".encode()
    return send(base, "POST", "/api/documents", data, f"multipart/form-data; boundary={b}")


def main():
    base, out = sys.argv[1], sys.argv[2]
    lines, res, made = [], {"PASS": 0, "FAIL": 0}, []

    def check(tc, name, ok, detail):
        k = "PASS" if ok else "FAIL"
        res[k] += 1
        lines.append(f"{k} | {tc} | {name} | {detail}")

    # (헤더에 넣을 filename, title 파라미터, 기대 제목, 설명)
    cases = [
        ("../../[QA]evil.txt", None, "[QA]evil", "상대 경로(DEF-003 원래 재현)"),
        ("/etc/qa/[QA]abs.txt", None, "[QA]abs", "절대 경로(슬래시)"),
        (f"a{BS}b{BS}[QA]c.txt", None, "[QA]c", "백슬래시 경로(raw 전송)"),
        (f"a{BS}{BS}b{BS}{BS}[QA]esc.txt", None, "[QA]esc", "백슬래시 경로(이스케이프 전송)"),
        (f"C:{BS}{BS}Users{BS}{BS}x{BS}{BS}[QA]win.TXT", None, "[QA]win", "윈도우 절대 경로 + 대문자 확장자"),
        ("..//..//[QA]mix　.txt", None, "[QA]mix", "연속 슬래시 + 끝 전각 공백(strip)"),
        ("[QA]a.b.c.txt", None, "[QA]a.b.c", "점 여러 개 → 마지막 확장자만 제거"),
        (".txt", None, "제목 없음", "확장자만"),
        ("   .txt", None, "제목 없음", "공백만 + 확장자"),
        ("dir/.txt", None, "제목 없음", "경로 + 확장자만"),
        ("../../[QA]ignored.txt", "  [QA] 명시 제목  ", "[QA] 명시 제목", "title 파라미터 우선(앞뒤 공백 제거)"),
        ("../../[QA]fallback.txt", "   ", "[QA]fallback", "title이 공백만이면 파일명 사용"),
    ]
    for fname, title, want, desc in cases:
        c, r = upload(base, fname, title)
        got = r.get("title") if isinstance(r, dict) else None
        if isinstance(r, dict) and r.get("id"):
            made.append(r["id"])
        check("TC-F01-E08", f"{desc}: filename={fname!r}", c == 201 and got == want,
              f"{c} id={r.get('id') if isinstance(r, dict) else ''} 제목={got!r} 기대={want!r}"
              + ("" if c == 201 else f" 응답={r}"))

    # 확장자 없는 경로 이름은 형식 오류로 거부되어야 한다(제목 처리 이전 단계)
    c, r = upload(base, "../../[QA]noext")
    check("TC-F01-E01", "확장자 없음 → 400", c == 400, f"{c} {r}")

    # tagIds 검증 메시지(QA-007 nit). 대상은 이번에 만든 첫 문서
    doc = made[0]
    j = "application/json; charset=utf-8"
    for name, body, want_code, want_msg in [
        ("tagIds 누락", {"categoryId": None}, 400, "태그 목록(tagIds)을 보내 주세요"),
        ("tagIds: null", {"categoryId": None, "tagIds": None}, 400, "태그 목록(tagIds)을 보내 주세요"),
        ("tagIds에 null 요소", {"categoryId": None, "tagIds": [None]}, 400, "태그 id에는 null을 넣을 수 없습니다."),
        ("빈 객체 {}", {}, 400, "태그 목록(tagIds)을 보내 주세요"),
        ("tagIds: [] (정상, 모두 제거)", {"categoryId": None, "tagIds": []}, 200, None),
    ]:
        c, r = send(base, "PATCH", f"/api/documents/{doc}/metadata", json.dumps(body).encode(), j)
        msg = r.get("message", "") if isinstance(r, dict) else str(r)
        ok = c == want_code and (want_msg is None or (msg.startswith(want_msg) and r.get("code") == "INVALID_REQUEST"
                                                       and "tagIds:" not in msg))
        check("QA-007 nit", name, ok, f"{c} {r if c != 200 else 'OK'}")

    lines.append(f"QA 생성 문서 id: {made}")
    lines.append(f"합계: PASS {res['PASS']} / FAIL {res['FAIL']}")
    with open(out, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
