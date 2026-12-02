"""크기 상한 테스트용 파일 생성기 (TC-F01-E05, TC-NF-04).

대용량 파일은 저장소에 넣지 않고 필요할 때 이 스크립트로 만든다.

사용법:
    python make_oversize.py <출력경로.txt> <바이트 수>
    예) 상한 20MB(미확정)보다 1바이트 큰 TXT
        python make_oversize.py over_limit.txt 20971521

내용은 DOC-C 문장을 반복한 UTF-8 텍스트이며, 정확히 지정한 바이트 수로 자른다.
멀티바이트 문자가 중간에 잘리지 않도록 마지막은 ASCII 공백으로 채운다.
"""
import sys

LINE = "재택근무제: 주 2일 이내에서 자택에서 근무한다. (QA 대용량 테스트용 가상 문장)\n".encode("utf-8")


def main() -> None:
    if len(sys.argv) != 3:
        print(__doc__)
        sys.exit(1)
    path, size = sys.argv[1], int(sys.argv[2])
    if size < 0:
        sys.exit("바이트 수는 0 이상이어야 한다.")
    with open(path, "wb") as f:
        written = 0
        while written + len(LINE) <= size:
            f.write(LINE)
            written += len(LINE)
        f.write(b" " * (size - written))
    print(f"{path}: {size} bytes")


if __name__ == "__main__":
    main()
