# QA 테스트 샘플 파일

모든 파일은 QA가 직접 만든 가상 데이터다. 실제 기관·개인정보·저작권 자료가 없다.
AI 정확도 평가용 문서(DOC-A~D)는 `tests/qa/eval/docs/`에 있다.

## valid/

| 파일 | 특징 | 관련 TC |
|---|---|---|
| long_paragraph_2000.txt | 문단 1(제목), 문단 2(줄바꿈 없는 2,000자), 문단 3(짧은 문장). 800자 분할 확인용 | TC-F01-03 |

## invalid/

| 파일 | 특징 | 관련 TC |
|---|---|---|
| unsupported_format.hwp | HWP 형식 바이트 흉내 | TC-F01-E01 |
| unsupported_format.docx | 확장자만 docx (내용은 일반 텍스트) | TC-F01-E01 |
| empty_0byte.txt | 0바이트 | TC-F01-E02 |
| whitespace_only.txt | 공백·탭·줄바꿈만 있음 | TC-F01-E02 |
| image_only_no_text.pdf | 이미지만 있고 텍스트 레이어가 없는 PDF(스캔본 가정) | TC-F01-E04 |
| corrupted_truncated.pdf | 정상 PDF의 앞 3000바이트만 남긴 손상 파일 | TC-F01-E05 |
| fake_extension.pdf | 확장자는 pdf, 내용은 일반 텍스트 | TC-F01-E06 |
| cp949_encoded.txt | DOC-C와 같은 내용을 CP949로 저장 | TC-F01-E07 |

## 대용량 파일

저장소에 넣지 않는다. 필요할 때 만든다.

```
python make_oversize.py over_20mb.txt 20971521   # 20MB + 1바이트 (TC-F01-E03)
python make_oversize.py edge_20mb.txt 20971520   # 정확히 20MB (경계값)
python make_oversize.py perf_5mb.txt 5242880     # NFR-02 측정용
```
