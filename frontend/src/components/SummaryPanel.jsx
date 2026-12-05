import { useState } from "react";
import { generateSummary } from "../api/documents.js";
import ErrorMessage from "./ErrorMessage.jsx";

// F-02 요약·키워드. AI 결과이므로 "AI 생성" 표시와 검증 상태(키워드 원문 대조)를 함께 보여 준다 (D-42, D-52)
function SummaryPanel({ documentId, summary, onGenerated }) {
  const [error, setError] = useState(null);
  const [isGenerating, setIsGenerating] = useState(false);

  const handleGenerate = async () => {
    setIsGenerating(true);
    setError(null);
    try {
      onGenerated(await generateSummary(documentId));
    } catch (generateError) {
      // 실패해도 기존 요약은 서버에 그대로 남아 있으므로 화면도 바꾸지 않는다 (D-41)
      setError(generateError);
    } finally {
      setIsGenerating(false);
    }
  };

  return (
    <section className="card summary-panel">
      <div className="section-header">
        <h2>AI 요약·키워드</h2>
        <button type="button" className="button" onClick={handleGenerate} disabled={isGenerating}>
          {isGenerating ? "생성 중…" : summary ? "다시 생성" : "요약 생성"}
        </button>
      </div>
      <ErrorMessage error={error} />

      {!summary && !isGenerating && <p className="empty">아직 요약이 없습니다. [요약 생성]을 눌러 만드세요.</p>}

      {summary && (
        <>
          <div className="answer-badges">
            <span className="badge badge-ai">AI 생성</span>
            {summary.mock && <span className="badge badge-mock">테스트용(Mock) 결과</span>}
            {/* D-97: 어떤 모델이 만든 요약인지 알 수 있게 모델명을 보여 준다(생성 시각은 범위 밖) */}
            <span className="field-help">모델: {summary.model}</span>
            <span className="field-help">
              · 키워드 원문 대조: {summary.verifiedKeywordCount} / {summary.keywords.length} 확인
            </span>
          </div>
          <p className="answer-text">{summary.summary}</p>
          <div>
            {summary.keywords.map((item) => (
              <span
                key={item.keyword}
                className={item.foundInText ? "tag" : "tag tag-unverified"}
                title={item.foundInText ? "원문에 있는 낱말" : "원문에서 찾지 못한 낱말"}
              >
                {item.keyword}
                {!item.foundInText && " (원문 미확인)"}
              </span>
            ))}
          </div>
          <p className="field-help">AI가 만든 요약입니다. 중요한 내용은 아래 원문 조각으로 확인해 주세요.</p>
        </>
      )}
    </section>
  );
}

export default SummaryPanel;
