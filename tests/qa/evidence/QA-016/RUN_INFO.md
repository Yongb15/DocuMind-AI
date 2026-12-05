# QA-016 실행 정보 (D-96)

- 검증 대상: PR #35 fix/pdf-linebreak-search, head 886ba8b. develop 772c9a0과 merge-tree 충돌 없음(tree 5f051af)
- 빌드: 단독 137/137, 병합 트리 149/149 (samples/ 포함 archive)
- 서버: 병합 트리 bootJar 포트 8080, Mock normal, MySQL documind(공유), 2026-12-05 기동, 점검 후 해당 프로세스만 종료
- QA 데이터: 질문 id 93~124 (전각 "［ＱＡ］" 접두사)
- 재현 v2/v3(평가 문서 4개 범위)는 2026-12-03 Chunk 덤프 사용(평가 문서 Chunk는 그 뒤 바뀌지 않음, API 대조로 확인)

| 파일 | 내용 |
|---|---|
| api_search_v3_result.txt | f03_search_v3.py 결과(DEF-006 질문, D-99 한계, 평가셋 29문항 API 대조) |
| replica_v2_eval.txt / replica_v3_eval.txt | 평가 문서 범위 재현 v2·v3 |
