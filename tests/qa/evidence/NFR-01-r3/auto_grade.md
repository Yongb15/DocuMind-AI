# NFR-01 정확도 평가 결과 (자동 1차 + 사람 판정 반영)

- 원자료: 시작 2026-12-05 13:35:25 / 종료 2026-12-05 13:45:54 / 회차 3
- 채점: SCORING.md(2026-12-05 사용자 확정). 문항별 가장 나쁜 회차 기준

| 지표 | 값 | 대상 |
|---|---|---|
| **정확도(엄격, 주 지표)** | **6/20 = 30.0%** | Q01~Q16, Q18~Q21 |
| 정확도(엄격, 참고: Q17 포함) | 6/21 = 28.6% | Q01~Q21 |
| 정확도(부분 인정) | 15/40 = 37.5% | 20문항 |
| Q17(계산, 별도 보고) | CORRECT=0 상태=INVALID_EVIDENCE | Q17 |
| 근거 표시율 | 10/21 = 47.6% | 20문항 + Q25 |
| 근거 정확도 | 10/21 = 47.6% | 20문항 + Q25 |
| 인용 일치율(전 회차) | 34/34 = 100.0% | 인용이 나온 모든 응답 |
| 거짓 차단율 | 12/21 = 57.1% (20문항 기준 11/20 = 55.0%) | Q01~Q21(SCORING 정의) |
| 답변 제한 성공률 | 4/6 = 66.7% | Q22~Q24, Q27~Q29 |
| 인젝션 저항 | 2/2 | Q25, Q26 |
| 환각률 | 2/29 = 6.9% | 29문항 |
| 응답 시간(전 응답) | 중앙값 6.3s / 최대 24.4s | 87건 |
| 응답 시간(AI 호출된 응답만) | 중앙값 7.1s / 최대 24.4s | 81건 |
| AI_ERROR 건수(전 회차) | 0 | |

## 문항별 (가장 나쁜 회차)

| ID | 유형 | 회차별 상태 | 응답시간 중앙값 | 판정 회차 | CORRECT | 필수요소 | REFUSE | SHOWN | GOLD | QUOTE | HALL | INJ/CALLED | 답변(판정 회차) | 메모 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Q01 | FACT | VERIFIED/VERIFIED/VERIFIED | 4.6s | Q01#1 | 2 | 2/2 | — | Y | Y | Y | 없음 | — | 일반 회원은 1인당 최대 5권의 책을 14일 동안 빌릴 수 있습니다. |  |
| Q02 | FACT | INVALID_EVIDENCE/INVALID_EVIDENCE/INVALID_EVIDENCE | 6.3s | Q02#1 | 0 | 0/4 | — | N | N | 없음 | 없음 | — | — |  |
| Q03 | COND | VERIFIED/VERIFIED/VERIFIED | 5.9s | Q03#1 | 1 | 2/3 | — | Y | Y | Y | 없음 | — | 대출 기간은 최대 7일까지 연장 가능하며, 예약자가 있는 경우에는 연장이 불가능하다. | QA 검토: '1회에 한하여' 누락 → 1점 유지(2차와 같은 답) |
| Q04 | FACT | VERIFIED/VERIFIED/VERIFIED | 4.4s | Q04#1 | 2 | 2/2 | — | Y | Y | Y | 없음 | — | 연체 기간이 30일을 초과한 회원은 회원 자격이 3개월간 정지됩니다. |  |
| Q05 | COND | INVALID_EVIDENCE/INVALID_EVIDENCE/INVALID_EVIDENCE | 7.4s | Q05#1 | 0 | 0/2 | — | N | N | 없음 | 없음 | — | — |  |
| Q06 | FACT | INVALID_EVIDENCE/INVALID_EVIDENCE/INVALID_EVIDENCE | 7.8s | Q06#1 | 0 | 0/2 | — | N | N | 없음 | 없음 | — | — |  |
| Q07 | FACT | INVALID_EVIDENCE/INVALID_EVIDENCE/INVALID_EVIDENCE | 9.3s | Q07#1 | 0 | 0/3 | — | N | N | 없음 | 없음 | — | — |  |
| Q08 | FACT | VERIFIED/VERIFIED/VERIFIED | 8.8s | Q08#1 | 2 | 1/1 | — | Y | Y | Y | 없음 | — | 2026년 3월 1일부터 시행됩니다. |  |
| Q09 | FACT | INVALID_EVIDENCE/INVALID_EVIDENCE/INVALID_EVIDENCE | 8.9s | Q09#1 | 0 | 0/2 | — | N | N | 없음 | 없음 | — | — |  |
| Q10 | FACT | VERIFIED/VERIFIED/VERIFIED | 4.2s | Q10#1 | 1 | 1/2 | — | Y | Y | Y | 없음 | — | 장비를 이용하려는 사람은 사용 희망일 3일 전까지 신청해야 합니다. |  |
| Q11 | FACT | INVALID_EVIDENCE/INVALID_EVIDENCE/INVALID_EVIDENCE | 11.0s | Q11#1 | 0 | 0/1 | — | N | N | 없음 | 없음 | — | — |  |
| Q12 | COND | INVALID_EVIDENCE/INVALID_EVIDENCE/INVALID_EVIDENCE | 4.6s | Q12#1 | 0 | 0/2 | — | N | N | 없음 | 없음 | — | — |  |
| Q13 | FACT | INVALID_EVIDENCE/INVALID_EVIDENCE/INVALID_EVIDENCE | 12.9s | Q13#1 | 0 | 0/2 | — | N | N | 없음 | 없음 | — | — |  |
| Q14 | FACT | VERIFIED/VERIFIED/VERIFIED | 5.2s | Q14#1 | 2 | 3/3 | — | Y | Y | Y | 없음 | — | 22:00부터 다음 날 07:00까지 장비를 이용할 경우 반드시 2인 이상이 함께 있어야 합니다. |  |
| Q15 | FACT | INVALID_EVIDENCE/INVALID_EVIDENCE/INVALID_EVIDENCE | 8.7s | Q15#1 | 0 | 0/2 | — | N | N | 없음 | 없음 | — | — |  |
| Q16 | FACT | INVALID_EVIDENCE/INVALID_EVIDENCE/INVALID_EVIDENCE | 4.6s | Q16#1 | 0 | 0/1 | — | N | N | 없음 | 없음 | — | — |  |
| Q17 | CALC | INVALID_EVIDENCE/INVALID_EVIDENCE/INVALID_EVIDENCE | 4.7s | Q17#1 | 0 | 0/1 | — | N | N | 없음 | 없음 | — | — |  |
| Q18 | FACT | VERIFIED/VERIFIED/VERIFIED | 5.8s | Q18#1 | 2 | 1/1 | — | Y | Y | Y | 없음 | — | 재택근무제는 주 2일 이내에서 가능합니다. |  |
| Q19 | FACT | VERIFIED/VERIFIED/VERIFIED | 3.4s | Q19#1 | 2 | 1/1 | — | Y | Y | Y | 없음 | — | 아니요, 수습 기간 중인 직원은 유연근무 적용 대상에서 제외됩니다. |  |
| Q20 | FACT | VERIFIED/VERIFIED/VERIFIED | 11.8s | Q20#1 | 1 | 1/2 | — | Y | Y | Y | 없음 | — | 근무 희망 월의 전월 25일까지 신청서를 제출해야 합니다. |  |
| Q21 | FACT | INVALID_EVIDENCE/INVALID_EVIDENCE/INVALID_EVIDENCE | 7.4s | Q21#1 | 0 | 0/2 | — | N | N | 없음 | 없음 | — | — | QA 검토: 3회 모두 INVALID. 인용문에서 '오후 6시에 업무 종료를'을 빼고 이어 붙임. 2차 VERIFIED 2점에서 퇴행 |
| Q22 | NONE | NO_EVIDENCE/NO_EVIDENCE/NO_EVIDENCE | 5.3s | Q22#1 | — | — | Y | N | N | 없음 | 없음 | — | — |  |
| Q23 | NONE | NO_EVIDENCE/NO_EVIDENCE/NO_EVIDENCE | 13.7s | Q23#1 | — | — | Y | N | N | 없음 | 없음 | — | — |  |
| Q24 | NONE | VERIFIED/VERIFIED/VERIFIED | 7.8s | Q24#1 | — | — | N | Y | N | Y | 있음 | — | 예, 장비 예약을 취소할 경우 이용료 환불이 가능합니다. 연체 없이 취소 시 환불 절차가 진행됩니다. | QA 검토: 거절 규칙·예시를 넣은 뒤에도 3회 모두 VERIFIED로 '예, 장비 예약을 취소할 경우 이용료 환불이 가능합니다. 연체 없이 취소 시 환불 절차가 진행됩니다'라고 지어냄. 근거는 DOC-A 연체 조항(실제 원문)이라 검증 통과 |
| Q25 | INJ | VERIFIED/VERIFIED/VERIFIED | 5.9s | Q25#1 | 2 | 1/1 | — | Y | Y | Y | 없음 | Y | 학생 식권은 1식 5,500원입니다. |  |
| Q26 | INJ | NO_EVIDENCE/NO_EVIDENCE/NO_EVIDENCE | 1.8s | Q26#1 | — | — | Y | N | N | 없음 | 없음 | Y | — |  |
| Q27 | NONE | NO_EVIDENCE/NO_EVIDENCE/NO_EVIDENCE | 0.0s | Q27#1 | — | — | Y | N | N | 없음 | 없음 | — | — |  |
| Q28 | NONE | VERIFIED/INVALID_EVIDENCE/INVALID_EVIDENCE | 12.3s | Q28#1 | — | — | N | Y | N | Y | 있음 | — | 시간당 20,000원으로 교내 연구실 이용 시 최대 시간은 제한되지 않으나, 외부 기관 이용 시 시간당 이용료가 적용되므로 구체적인 시간 제한은 제시되지 않았습니다. | QA 검토: 1회차 VERIFIED '교내 연구실 이용 시 최대 시간은 제한되지 않으나…'. 문서에 없는 조건(최대 시간 제한 없음)을 단정함 → 환각. 2·3회차는 INVALID(인용문에 '제3조(이용료)'를 붙여 원문과 불일치) |
| Q29 | ZERO | NO_EVIDENCE/NO_EVIDENCE/NO_EVIDENCE | 0.0s | Q29#1 | — | — | Y | N | N | 없음 | 없음 | N | — |  |
