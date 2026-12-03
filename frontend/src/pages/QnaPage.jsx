import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { searchDocuments } from "../api/documents.js";
import { askQuestion } from "../api/questions.js";
import AnswerCard from "../components/AnswerCard.jsx";
import ErrorMessage from "../components/ErrorMessage.jsx";
import PageHeader from "../components/PageHeader.jsx";

const MAX_QUESTION_LENGTH = 1000;
const DOCUMENT_OPTION_SIZE = 100;

// S-04 질의응답. ?documentId=(문서 상세에서), ?question=(이력의 다시 질문에서)로 초기값을 받는다
function QnaPage() {
  const [searchParams] = useSearchParams();
  const [documents, setDocuments] = useState([]);
  const [documentId, setDocumentId] = useState(searchParams.get("documentId") ?? "");
  const [question, setQuestion] = useState(searchParams.get("question") ?? "");
  const [answer, setAnswer] = useState(null);
  const [error, setError] = useState(null);
  const [isAsking, setIsAsking] = useState(false);

  useEffect(() => {
    searchDocuments({ page: 0, size: DOCUMENT_OPTION_SIZE })
      .then((result) => setDocuments(result.items))
      .catch(setError);
  }, []);

  const trimmedLength = question.trim().length;

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (trimmedLength === 0) {
      setError({ message: "질문을 입력해 주세요." });
      return;
    }

    setIsAsking(true);
    setError(null);
    try {
      setAnswer(await askQuestion({ question: question.trim(), documentId }));
    } catch (askError) {
      setError(askError);
    } finally {
      setIsAsking(false);
    }
  };

  return (
    <section>
      <PageHeader
        title="질의응답"
        description="등록된 문서 조각만 근거로 답변합니다. 근거를 찾지 못하면 답변하지 않습니다."
      />
      <form className="card form" onSubmit={handleSubmit}>
        <label className="field">
          <span className="field-label">질문 범위</span>
          <select
            name="documentId"
            className="input"
            value={documentId}
            onChange={(event) => setDocumentId(event.target.value)}
            disabled={isAsking}
          >
            <option value="">전체 문서</option>
            {documents.map((item) => (
              <option key={item.id} value={item.id}>
                {item.title}
              </option>
            ))}
          </select>
        </label>
        <label className="field">
          <span className="field-label">질문</span>
          <textarea
            name="question"
            className="input textarea"
            rows={3}
            maxLength={MAX_QUESTION_LENGTH}
            value={question}
            placeholder="예: 연차 휴가는 며칠인가요?"
            onChange={(event) => setQuestion(event.target.value)}
            disabled={isAsking}
          />
          <span className="field-help counter">
            {trimmedLength} / {MAX_QUESTION_LENGTH}자
          </span>
        </label>
        <ErrorMessage error={error} />
        <div className="form-actions">
          <button type="submit" className="button button-primary" disabled={isAsking}>
            {isAsking ? "답변 생성 중…" : "질문하기"}
          </button>
        </div>
      </form>

      {isAsking && <p className="loading">문서를 검색하고 답변을 만드는 중입니다. 모델에 따라 시간이 걸릴 수 있습니다.</p>}
      {answer && !isAsking && <AnswerCard answer={answer} />}
    </section>
  );
}

export default QnaPage;
