import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { searchDocuments } from "../api/documents.js";
import { getQuestionHistory } from "../api/questions.js";
import AnswerStatusBadge from "../components/AnswerStatusBadge.jsx";
import ErrorMessage from "../components/ErrorMessage.jsx";
import PageHeader from "../components/PageHeader.jsx";
import Pagination from "../components/Pagination.jsx";
import { formatDateTime } from "../utils/format.js";

const DOCUMENT_OPTION_SIZE = 100;

// S-05 질의 이력 목록. 필터·페이지를 주소에 두어 상세에서 돌아와도 유지한다
function HistoryPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const documentId = searchParams.get("documentId") ?? "";
  const page = Number(searchParams.get("page") ?? 0);

  const [documents, setDocuments] = useState([]);
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    searchDocuments({ page: 0, size: DOCUMENT_OPTION_SIZE })
      .then((loaded) => setDocuments(loaded.items))
      .catch(setError);
  }, []);

  useEffect(() => {
    let ignore = false;
    setError(null);
    getQuestionHistory({ documentId, page })
      .then((loaded) => {
        if (!ignore) {
          setResult(loaded);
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
  }, [documentId, page]);

  const updateParams = (nextDocumentId, nextPage) => {
    const next = new URLSearchParams();
    if (nextDocumentId) {
      next.set("documentId", nextDocumentId);
    }
    if (nextPage > 0) {
      next.set("page", String(nextPage));
    }
    setSearchParams(next);
  };

  return (
    <section>
      <PageHeader title="질의 이력" description="저장된 질문과 답변 검증 상태를 최신순으로 봅니다." />
      <div className="card search-form history-filter">
        <select
          name="documentId"
          className="input"
          value={documentId}
          aria-label="문서 필터"
          onChange={(event) => updateParams(event.target.value, 0)}
        >
          <option value="">전체 질문</option>
          {documents.map((item) => (
            <option key={item.id} value={item.id}>
              {item.title}
            </option>
          ))}
        </select>
      </div>

      <ErrorMessage error={error} />

      {result && result.items.length === 0 && <p className="empty card">저장된 질의 이력이 없습니다.</p>}

      {result && result.items.length > 0 && (
        <>
          <p className="result-count">총 {result.totalElements}건</p>
          <ul className="document-list">
            {result.items.map((item) => (
              <li key={item.id} className="document-item">
                <div className="document-main">
                  <Link to={`/history/${item.id}`} className="document-title">
                    {item.question}
                  </Link>
                  <div className="document-meta">
                    <AnswerStatusBadge status={item.status} />
                    <span>{item.documentTitle ?? "전체 문서"}</span>
                    <span>{formatDateTime(item.createdAt)}</span>
                    {item.model === "mock" && <span className="badge badge-mock">Mock</span>}
                  </div>
                </div>
              </li>
            ))}
          </ul>
          <Pagination
            page={result.page}
            totalPages={result.totalPages}
            onChange={(nextPage) => updateParams(documentId, nextPage)}
          />
        </>
      )}
    </section>
  );
}

export default HistoryPage;
