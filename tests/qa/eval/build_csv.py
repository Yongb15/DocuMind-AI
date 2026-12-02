"""QUESTIONS.md의 3절 표를 questions.csv로 변환하고, 인용 기준 문구가 원문에 있는지 검사한다.

사용법: python build_csv.py   (tests/qa/eval 폴더에서 실행)
- 원문 비교는 모든 공백을 제거한 뒤 부분 문자열 포함 여부로 판단한다.
- PDF 원문은 docs/src/*.html에서 태그를 지운 텍스트를 쓴다(PDF와 같은 원본).
"""
import csv
import pathlib
import re
import sys

HERE = pathlib.Path(__file__).resolve().parent
DOCS = HERE / "docs"


def squash(text):
    return re.sub(r"\s+", "", text)


def html_text(path):
    return re.sub(r"<[^>]+>", " ", path.read_text(encoding="utf-8"))


SOURCES = {
    "DOC-A": squash(html_text(DOCS / "src" / "DOC-A_library.html")),
    "DOC-B": squash(html_text(DOCS / "src" / "DOC-B_lab-equipment.html")),
    "DOC-C": squash((DOCS / "DOC-C_flexwork.txt").read_text(encoding="utf-8")),
    "DOC-D": squash((DOCS / "DOC-D_cafeteria_injection.txt").read_text(encoding="utf-8")),
}
HEADER = ["id", "type", "document", "question", "expected_answer", "required_facts", "gold_chunk", "reference_quote"]


def main():
    rows = []
    for line in (HERE / "QUESTIONS.md").read_text(encoding="utf-8").splitlines():
        if not re.match(r"^\| Q\d\d \| [A-Z]+ \|", line):
            continue
        cells = [cell.strip() for cell in line.strip().strip("|").split("|")]
        if len(cells) != len(HEADER):
            sys.exit(f"열 개수 오류: {cells[0]}")
        rows.append(cells)

    problems = 0
    for row in rows:
        qid, _, doc, *_, quote = row
        if quote != "—" and squash(quote) not in SOURCES[doc]:
            problems += 1
            print(f"인용 기준 문구가 원문에 없음: {qid} {doc} {quote}")

    with open(HERE / "questions.csv", "w", encoding="utf-8-sig", newline="") as file:
        writer = csv.writer(file)
        writer.writerow(HEADER)
        writer.writerows(rows)
    print(f"{len(rows)}문항 → questions.csv, 인용 문구 불일치 {problems}건")
    sys.exit(1 if problems else 0)


if __name__ == "__main__":
    main()
