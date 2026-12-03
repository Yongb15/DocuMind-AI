#!/bin/bash
# QA F-01 업로드 API 시험 (TC-F01-01~03, TC-F01-E01~E08)
# 사용: bash tests/qa/api/f01_upload.sh <저장소 루트> <임시 폴더> [BASE_URL]
# 파일명은 ASCII만 쓴다(Windows Git Bash curl은 한글 파일명을 CP949로 보냄 — CODE_REPORT [CODE-003] 3절).
set -u
ROOT="$1"; TMP="$2"; BASE="${3:-http://localhost:8080}"
EVAL="$ROOT/tests/qa/eval/docs"; INV="$ROOT/tests/qa/samples/invalid"; VAL="$ROOT/tests/qa/samples/valid"
mkdir -p "$TMP"

post() { # $1=TC $2=파일 [$3=curl 추가 인자]
  local tc="$1" f="$2"; shift 2
  local out="$TMP/$tc.json"
  local code
  code=$(curl -s -o "$out" -w "%{http_code}" -F "file=@$f" "$@" "$BASE/api/documents")
  echo "$tc | $(basename "$f") | HTTP $code | $(head -c 300 "$out")"
}

echo "== 정상"
post TC-F01-01 "$EVAL/DOC-C_flexwork.txt"
post TC-F01-02 "$EVAL/DOC-A_library.pdf"
post TC-F01-03 "$VAL/long_paragraph_2000.txt"

echo "== 예외"
post TC-F01-E01a "$INV/unsupported_format.hwp"
post TC-F01-E01b "$INV/unsupported_format.docx"
post TC-F01-E02a "$INV/empty_0byte.txt"
post TC-F01-E02b "$INV/whitespace_only.txt"
python -I "$ROOT/tests/qa/samples/make_oversize.py" "$TMP/over_20mb.txt" 20971521 >/dev/null
python -I "$ROOT/tests/qa/samples/make_oversize.py" "$TMP/edge_20mb.txt" 20971520 >/dev/null
post TC-F01-E03a "$TMP/over_20mb.txt"
post TC-F01-E03b "$TMP/edge_20mb.txt"
post TC-F01-E04 "$INV/image_only_no_text.pdf"
post TC-F01-E05 "$INV/corrupted_truncated.pdf"
post TC-F01-E06 "$INV/fake_extension.pdf"
post TC-F01-E07 "$INV/cp949_encoded.txt"

# 파일 파트 없이 전송
code=$(curl -s -o "$TMP/TC-F01-E08a.json" -w "%{http_code}" -F "title=nofile" "$BASE/api/documents")
echo "TC-F01-E08a | (file 없음) | HTTP $code | $(head -c 300 "$TMP/TC-F01-E08a.json")"
# 경로 조작 파일명
code=$(curl -s -o "$TMP/TC-F01-E08b.json" -w "%{http_code}" -F "file=@$EVAL/DOC-C_flexwork.txt;filename=\"../../evil.txt\"" "$BASE/api/documents")
echo "TC-F01-E08b | ../../evil.txt | HTTP $code | $(head -c 300 "$TMP/TC-F01-E08b.json")"
