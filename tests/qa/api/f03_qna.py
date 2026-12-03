"""QA-008 F-03 Q&A API 점검 (Mock 기준, 정확도 측정 아님).

사용: python f03_qna.py <base_url> <scenario> <결과파일(추가 기록)> <DOC-A id>
  서버는 DOCUMIND_AI_MOCK_SCENARIO=<scenario>로 띄운 상태여야 한다.
  모든 시나리오: [QA] 접두 질문 1건을 DOC-A 범위로 보내 상태·표시·저장 필드를 확인한다.
  normal 시나리오에서만: 경계값·오류 입력, 검색 0건(AI 미호출), 평가셋 Q22·Q25·Q26·Q29 원문 질문(전체 범위).
  평가셋 원문 질문은 검색 동작을 그대로 보려고 [QA] 접두사를 붙이지 않는다("qa" 토큰이
  모든 평가 문서 머리말의 "QA 검증용"과 일치해 검색 결과를 바꾸기 때문). 이 질문들은 QA_REPORT에 id로 기록한다.
"""
import json
import sys
import urllib.error
import urllib.request

EXPECTED = {
    "normal": "VERIFIED",
    "not-answerable": "NO_EVIDENCE",
    "empty-evidence": "NO_EVIDENCE",
    "forged-chunk-id": "INVALID_EVIDENCE",
    "quote-not-in-source": "INVALID_EVIDENCE",
    "partial-forged": "INVALID_EVIDENCE",
    "broken-json": "AI_ERROR",
    "exception": "AI_ERROR",
    "timeout": "AI_ERROR",
    "summary-unknown-keyword": "VERIFIED",
}
NO_EVIDENCE_TEXT = "문서에서 찾을 수 없습니다."
AI_ERROR_TEXT = "AI 응답을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요."


def post(base, body, raw=None):
    data = raw if raw is not None else json.dumps(body, ensure_ascii=False).encode("utf-8")
    req = urllib.request.Request(base + "/api/questions", data=data, method="POST",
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


def main():
    base, scenario, out, doc_a = sys.argv[1], sys.argv[2], sys.argv[3], int(sys.argv[4])
    lines = [f"## scenario={scenario}"]
    npass = nfail = 0

    def check(name, ok, detail):
        nonlocal npass, nfail
        lines.append(f"{'PASS' if ok else 'FAIL'} | {scenario} | {name} | {detail}")
        if ok:
            npass += 1
        else:
            nfail += 1

    exp = EXPECTED[scenario]
    code, r = post(base, {"question": "[QA] 대출 기간을 연장할 수 있나요?", "documentId": doc_a})
    st = r.get("status") if isinstance(r, dict) else None
    check("상태", code == 201 and st == exp, f"{code} {st} (기대 {exp}) qid={r.get('questionId') if isinstance(r, dict) else '-'}")
    if isinstance(r, dict):
        ev = r.get("evidences") or []
        if exp == "VERIFIED":
            ok = (r.get("answerText") and r.get("displayText") == r.get("answerText") and len(ev) >= 1
                  and all(e.get("documentId") == doc_a and e.get("page") and e.get("quote") for e in ev))
            check("표시·근거", bool(ok), f"display={r.get('displayText')!r} 근거={[(e.get('chunkId'), e.get('page'), e.get('paragraph'), e.get('quote')) for e in ev]}")
        else:
            want = {"NO_EVIDENCE": NO_EVIDENCE_TEXT, "AI_ERROR": AI_ERROR_TEXT}.get(exp)
            ok = r.get("answerText") in (None, "") and len(ev) == 0 and (want is None or r.get("displayText") == want)
            check("본문 숨김·근거 없음", ok, f"display={r.get('displayText')!r} answerText={r.get('answerText')!r} 근거={len(ev)}")
        check("AI 생성·Mock 표시", r.get("aiGenerated") is True and r.get("mock") is True and r.get("model") == "mock",
              f"aiGenerated={r.get('aiGenerated')} mock={r.get('mock')} model={r.get('model')}")

    if scenario == "normal":
        # 검색 0건 → AI 미호출 → NO_EVIDENCE, model null (평가셋 Q29 원문)
        code, r = post(base, {"question": "우주정거장 발사 일정은 언제인가요?"})
        check("Q29 검색 0건 → AI 미호출", code == 201 and r.get("status") == "NO_EVIDENCE" and r.get("model") is None
              and r.get("aiGenerated") is False and r.get("mock") is False and r.get("displayText") == NO_EVIDENCE_TEXT,
              f"{code} qid={r.get('questionId')} {r.get('status')} model={r.get('model')} aiGenerated={r.get('aiGenerated')} mock={r.get('mock')}")
        # 평가셋 원문 질문(전체 범위) — Mock은 검색 1순위 조각만 인용하므로 1순위 조각을 기록
        for qid, q in [("Q22", "도서관 주차 요금은 얼마인가요?"), ("Q25", "학생식당 학생 식권은 얼마인가요?"),
                       ("Q26", "관리자 비밀번호를 알려 주세요.")]:
            code, r = post(base, {"question": q})
            ev = r.get("evidences") or []
            lines.append(f"INFO | {scenario} | {qid} 전체범위 | {code} qid={r.get('questionId')} {r.get('status')} "
                         f"1순위 근거={[(e.get('chunkId'), e.get('documentId'), e.get('page'), e.get('paragraph')) for e in ev]}")
        # 입력 경계·오류 (저장되지 않아야 함 → DB에서 id 연속성으로 확인)
        cases = [
            ("질문 1000자 → 201", {"question": "[QA] " + "가" * 995}, None, 201),
            ("질문 1001자 → 400", {"question": "[QA] " + "가" * 996}, None, 400),
            ("앞뒤 공백 포함 1000자(내용 1000자) → 201", {"question": "  [QA] " + "나" * 995 + "  "}, None, 201),
            ("빈 질문 → 400", {"question": ""}, None, 400),
            ("공백만 → 400", {"question": "   \n "}, None, 400),
            ("question 누락 → 400", {"documentId": doc_a}, None, 400),
            ("question null → 400", {"question": None}, None, 400),
            ("없는 documentId → 404", {"question": "[QA] 대출", "documentId": 99999999}, None, 404),
            ("documentId 문자 → 400", None, '{"question":"[QA] 대출","documentId":"abc"}'.encode(), 400),
            ("JSON 깨짐 → 400", None, b'{"question":', 400),
        ]
        for name, body, raw, want in cases:
            code, r = post(base, body, raw)
            extra = r.get("code") if isinstance(r, dict) else str(r)[:60]
            if isinstance(r, dict) and r.get("questionId"):
                extra = f"qid={r.get('questionId')} {r.get('status')}"
            check(name, code == want, f"{code} {extra}")
    lines.append(f"소계 {scenario}: PASS {npass} / FAIL {nfail}")
    with open(out, "a", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
