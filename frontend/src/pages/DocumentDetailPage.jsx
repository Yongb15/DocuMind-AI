import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { getDocument } from "../api/documents.js";
import ErrorMessage from "../components/ErrorMessage.jsx";
import PageHeader from "../components/PageHeader.jsx";
import { formatDateTime, formatLocation } from "../utils/format.js";

function DocumentDetailPage() {
  const { id } = useParams();
  const [detail, setDetail] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    // 빠르게 다른 문서로 이동했을 때 이전 요청 결과가 덮어쓰지 않도록 한다
    let ignore = false;
    setDetail(null);
    setError(null);
    getDocument(id)
      .then((result) => {
        if (!ignore) {
          setDetail(result);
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

  if (error) {
    return (
      <section>
        <PageHeader title="문서 상세" />
        <ErrorMessage error={error} />
        <Link to="/">문서 목록으로 이동</Link>
      </section>
    );
  }

  if (!detail) {
    return <p className="loading">불러오는 중…</p>;
  }

  return (
    <section>
      <PageHeader title={detail.title} />
      <dl className="card meta">
        <div>
          <dt>형식</dt>
          <dd>{detail.fileType}</dd>
        </div>
        <div>
          <dt>등록일</dt>
          <dd>{formatDateTime(detail.createdAt)}</dd>
        </div>
        <div>
          <dt>분류</dt>
          <dd>{detail.category ? detail.category.name : "미지정"}</dd>
        </div>
        <div>
          <dt>태그</dt>
          <dd>
            {detail.tags.length === 0
              ? "없음"
              : detail.tags.map((tag) => (
                <span key={tag.id} className="tag">
                  {tag.name}
                </span>
              ))}
          </dd>
        </div>
      </dl>

      <div className="section-header">
        <h2>원문 조각 ({detail.chunks.length}개)</h2>
        <Link to={`/qna?documentId=${detail.id}`} className="button">
          이 문서에 질문하기
        </Link>
      </div>
      <ol className="chunk-list">
        {detail.chunks.map((chunk) => (
          <li key={chunk.id} className="chunk">
            <div className="chunk-location">{formatLocation(chunk)}</div>
            <p className="chunk-text">{chunk.text}</p>
          </li>
        ))}
      </ol>
    </section>
  );
}

export default DocumentDetailPage;
