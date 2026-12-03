import { Link } from "react-router-dom";
import { formatDateTime } from "../utils/format.js";
import AnswerStatusBadge from "./AnswerStatusBadge.jsx";

// AI 결과에는 "AI 생성" 표시와 검증 상태를 함께 보여 준다 (CLAUDE.md 6절, 공고문 3.3)
function AnswerCard({ answer }) {
  return (
    <article className="card answer-card" aria-live="polite">
      <div className="answer-badges">
        <AnswerStatusBadge status={answer.status} />
        {answer.aiGenerated && <span className="badge badge-ai">AI 생성</span>}
        {answer.mock && <span className="badge badge-mock">테스트용(Mock) 결과</span>}
        <span className="answer-time">{formatDateTime(answer.createdAt)}</span>
      </div>
      <p className="answer-question">Q. {answer.question}</p>
      <p className={answer.status === "VERIFIED" ? "answer-text" : "answer-text answer-guide"}>
        {answer.displayText}
      </p>

      {answer.evidences.length > 0 && (
        <>
          <h3 className="evidence-title">근거 ({answer.evidences.length})</h3>
          <ul className="evidence-list">
            {answer.evidences.map((evidence, index) => (
              <li key={`${evidence.chunkId}-${index}`} className="evidence">
                <EvidenceLocation evidence={evidence} />
                <blockquote className="evidence-quote">{evidence.quote}</blockquote>
              </li>
            ))}
          </ul>
        </>
      )}
      {answer.status === "VERIFIED" && (
        <p className="field-help">
          근거 확인은 인용문이 원문에 있는지만 검사합니다. 답변 내용은 원문을 직접 확인해 주세요.
        </p>
      )}
    </article>
  );
}

function EvidenceLocation({ evidence }) {
  if (evidence.documentId == null) {
    return <div className="evidence-location">삭제된 문서</div>;
  }
  const position = evidence.page != null ? `p.${evidence.page}` : `문단 ${evidence.paragraph}`;
  return (
    <Link className="evidence-location" to={`/documents/${evidence.documentId}#chunk-${evidence.chunkId}`}>
      {evidence.documentTitle} · {position} · 조각 #{evidence.sequence} → 원문 보기
    </Link>
  );
}

export default AnswerCard;
