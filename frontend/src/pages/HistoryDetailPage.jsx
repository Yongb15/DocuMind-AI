import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { getQuestion } from "../api/questions.js";
import AnswerCard from "../components/AnswerCard.jsx";
import ErrorMessage from "../components/ErrorMessage.jsx";
import PageHeader from "../components/PageHeader.jsx";

// S-05 이력 상세: 당시 답변·근거를 질문 직후와 같은 카드로 다시 보여 준다
function HistoryDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [answer, setAnswer] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    let ignore = false;
    setAnswer(null);
    setError(null);
    getQuestion(id)
      .then((loaded) => {
        if (!ignore) {
          setAnswer(loaded);
        }
      })
      .catch((loadError) => {
        if (!ignore) {
          setError(loadError);
        }
      });
    return () => {
      ignore = true;
    };
  }, [id]);

  // 같은 질문과 범위를 S-04로 넘긴다(화면 흐름도의 "재질문")
  const handleAskAgain = () => {
    const params = new URLSearchParams({ question: answer.question });
    if (answer.documentId != null) {
      params.set("documentId", String(answer.documentId));
    }
    navigate(`/qna?${params.toString()}`);
  };

  return (
    <section>
      <div className="section-header">
        <PageHeader title="질의 이력 상세" />
        <Link to="/history" className="button">
          목록으로
        </Link>
      </div>
      <ErrorMessage error={error} />
      {!answer && !error && <p className="loading">불러오는 중…</p>}
      {answer && (
        <>
          <p className="field-help">
            질문 범위: {answer.documentTitle ?? "전체 문서"}
          </p>
          <AnswerCard answer={answer} />
          <div className="form-actions">
            <button type="button" className="button button-primary" onClick={handleAskAgain}>
              다시 질문
            </button>
          </div>
        </>
      )}
    </section>
  );
}

export default HistoryDetailPage;
