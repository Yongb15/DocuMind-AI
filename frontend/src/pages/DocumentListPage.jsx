import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { getCategories, getTags } from "../api/catalog.js";
import { searchDocuments } from "../api/documents.js";
import ErrorMessage from "../components/ErrorMessage.jsx";
import PageHeader from "../components/PageHeader.jsx";
import { formatDateTime } from "../utils/format.js";

// S-01 문서 목록·검색. 검색 조건을 주소(쿼리 문자열)에 두어 새로고침·뒤로 가기에도 유지한다
function DocumentListPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const keyword = searchParams.get("keyword") ?? "";
  const categoryId = searchParams.get("categoryId") ?? "";
  const tagId = searchParams.get("tagId") ?? "";
  const page = Number(searchParams.get("page") ?? 0);

  const [form, setForm] = useState({ keyword, categoryId, tagId });
  const [categories, setCategories] = useState([]);
  const [tags, setTags] = useState([]);
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    Promise.all([getCategories(), getTags()])
      .then(([loadedCategories, loadedTags]) => {
        setCategories(loadedCategories);
        setTags(loadedTags);
      })
      .catch(setError);
  }, []);

  useEffect(() => {
    // 주소가 바뀌면(뒤로 가기 포함) 입력란도 주소의 조건으로 맞춘다
    setForm({ keyword, categoryId, tagId });
    let ignore = false;
    setError(null);
    searchDocuments({ keyword, categoryId, tagId, page })
      .then((loaded) => {
        if (!ignore) {
          setResult(loaded);
        }
      })
      .catch((searchError) => {
        if (!ignore) {
          setError(searchError);
        }
      });
    return () => {
      ignore = true;
    };
  }, [keyword, categoryId, tagId, page]);

  const isFiltered = Boolean(keyword || categoryId || tagId);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((previous) => ({ ...previous, [name]: value }));
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    updateSearchParams({ ...form, keyword: form.keyword.trim(), page: 0 });
  };

  const handleReset = () => {
    updateSearchParams({ keyword: "", categoryId: "", tagId: "", page: 0 });
  };

  const handlePageChange = (nextPage) => {
    updateSearchParams({ keyword, categoryId, tagId, page: nextPage });
  };

  const updateSearchParams = (values) => {
    const next = new URLSearchParams();
    Object.entries(values).forEach(([key, value]) => {
      if (value !== "" && !(key === "page" && value === 0)) {
        next.set(key, String(value));
      }
    });
    setSearchParams(next);
  };

  return (
    <section>
      <div className="section-header">
        <PageHeader title="문서 목록" description="제목·요약 키워드·분류·태그로 문서를 찾습니다. 조건은 모두 만족해야 합니다." />
        <Link to="/documents/new" className="button button-primary">
          문서 등록
        </Link>
      </div>

      <form className="card search-form" onSubmit={handleSubmit}>
        <input
          type="search"
          name="keyword"
          className="input"
          value={form.keyword}
          placeholder="제목 또는 요약 키워드"
          aria-label="검색어"
          onChange={handleChange}
        />
        <select name="categoryId" className="input" value={form.categoryId} onChange={handleChange} aria-label="분류">
          <option value="">분류 전체</option>
          {categories.map((category) => (
            <option key={category.id} value={category.id}>
              {category.name}
            </option>
          ))}
        </select>
        <select name="tagId" className="input" value={form.tagId} onChange={handleChange} aria-label="태그">
          <option value="">태그 전체</option>
          {tags.map((tag) => (
            <option key={tag.id} value={tag.id}>
              {tag.name}
            </option>
          ))}
        </select>
        <button type="submit" className="button button-primary">
          검색
        </button>
        {isFiltered && (
          <button type="button" className="button" onClick={handleReset}>
            초기화
          </button>
        )}
      </form>

      <ErrorMessage error={error} />

      {result && result.items.length === 0 && (
        <p className="empty card">
          {isFiltered ? "검색 결과가 없습니다." : "등록된 문서가 없습니다. 먼저 문서를 등록해 주세요."}
        </p>
      )}

      {result && result.items.length > 0 && (
        <>
          <p className="result-count">총 {result.totalElements}건</p>
          <ul className="document-list">
            {result.items.map((item) => (
              <li key={item.id} className="document-item">
                <div className="document-main">
                  <Link to={`/documents/${item.id}`} className="document-title">
                    {item.title}
                  </Link>
                  <div className="document-meta">
                    <span className="badge">{item.fileType}</span>
                    <span>{item.category ? item.category.name : "분류 미지정"}</span>
                    <span>{formatDateTime(item.createdAt)}</span>
                    {item.hasSummary && <span className="badge badge-ai">요약 있음</span>}
                  </div>
                </div>
                <div className="document-tags">
                  {item.tags.map((tag) => (
                    <span key={tag.id} className="tag">
                      {tag.name}
                    </span>
                  ))}
                </div>
              </li>
            ))}
          </ul>
          {result.totalPages > 1 && (
            <nav className="pagination" aria-label="페이지 이동">
              <button
                type="button"
                className="button"
                disabled={result.page === 0}
                onClick={() => handlePageChange(result.page - 1)}
              >
                이전
              </button>
              <span>
                {result.page + 1} / {result.totalPages}
              </span>
              <button
                type="button"
                className="button"
                disabled={result.page + 1 >= result.totalPages}
                onClick={() => handlePageChange(result.page + 1)}
              >
                다음
              </button>
            </nav>
          )}
        </>
      )}
    </section>
  );
}

export default DocumentListPage;
