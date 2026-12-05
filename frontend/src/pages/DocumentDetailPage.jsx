import { useEffect, useState } from "react";
import { Link, useLocation, useParams } from "react-router-dom";
import { getDocument } from "../api/documents.js";
import ErrorMessage from "../components/ErrorMessage.jsx";
import MetadataEditor from "../components/MetadataEditor.jsx";
import PageHeader from "../components/PageHeader.jsx";
import SummaryPanel from "../components/SummaryPanel.jsx";
import { formatDateTime, formatLocation } from "../utils/format.js";

function DocumentDetailPage() {
  const { id } = useParams();
  const { hash } = useLocation();
  const [detail, setDetail] = useState(null);
  const [error, setError] = useState(null);
  const [isEditing, setIsEditing] = useState(false);

  useEffect(() => {
    // 빠르게 다른 문서로 이동했을 때 이전 요청 결과가 덮어쓰지 않도록 한다
    let ignore = false;
    setDetail(null);
    setError(null);
    setIsEditing(false);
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

  // 질의응답 근거 카드에서 #chunk-{id}로 들어오면 해당 조각으로 스크롤한다 (F-03-02 원문 확인)
  useEffect(() => {
    if (detail && hash) {
      document.getElementById(hash.slice(1))?.scrollIntoView({ block: "center" });
    }
  }, [detail, hash]);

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

  const handleMetadataSaved = (saved) => {
    setDetail((previous) => ({ ...previous, category: saved.category, tags: saved.tags }));
    setIsEditing(false);
  };

  return (
    <section>
      <div className="section-header">
        <PageHeader title={detail.title} />
        {!isEditing && (
          <button type="button" className="button" onClick={() => setIsEditing(true)}>
            분류·태그 편집
          </button>
        )}
      </div>
      {isEditing && (
        <MetadataEditor
          documentId={detail.id}
          category={detail.category}
          tags={detail.tags}
          onSaved={handleMetadataSaved}
          onCancel={() => setIsEditing(false)}
        />
      )}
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

      <SummaryPanel
        documentId={detail.id}
        summary={detail.summary}
        onGenerated={(summary) => setDetail((previous) => ({ ...previous, summary }))}
      />

      <div className="section-header">
        <h2>원문 조각 ({detail.chunks.length}개)</h2>
        <Link to={`/qna?documentId=${detail.id}`} className="button">
          이 문서에 질문하기
        </Link>
      </div>
      <ol className="chunk-list">
        {detail.chunks.map((chunk) => (
          <li
            key={chunk.id}
            id={`chunk-${chunk.id}`}
            className={hash === `#chunk-${chunk.id}` ? "chunk chunk-highlight" : "chunk"}
          >
            <div className="chunk-location">{formatLocation(chunk)}</div>
            <p className="chunk-text">{chunk.text}</p>
          </li>
        ))}
      </ol>
    </section>
  );
}

export default DocumentDetailPage;
