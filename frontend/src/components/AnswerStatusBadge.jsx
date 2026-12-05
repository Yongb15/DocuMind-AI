// 답변 상태 4종 (D-34). 색만으로 구분하지 않도록 글자로도 상태를 적는다
const STATUS_LABELS = {
  VERIFIED: "근거 확인됨",
  NO_EVIDENCE: "근거 없음",
  INVALID_EVIDENCE: "근거 불일치",
  AI_ERROR: "AI 오류",
};

function AnswerStatusBadge({ status }) {
  return (
    <span className={`status-badge status-${status.toLowerCase()}`} title={status}>
      {STATUS_LABELS[status] ?? status}
    </span>
  );
}

export default AnswerStatusBadge;
