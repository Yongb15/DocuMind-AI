import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getCategories, getTags } from "../api/catalog.js";
import { updateDocumentMetadata } from "../api/documents.js";
import ErrorMessage from "./ErrorMessage.jsx";

// S-03 분류 변경·태그 편집. 저장하면 태그는 선택한 목록으로 전체 교체된다 (D-38)
function MetadataEditor({ documentId, category, tags, onSaved, onCancel }) {
  const [categories, setCategories] = useState([]);
  const [allTags, setAllTags] = useState([]);
  const [categoryId, setCategoryId] = useState(category ? String(category.id) : "");
  const [tagIds, setTagIds] = useState(tags.map((tag) => tag.id));
  const [error, setError] = useState(null);
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    Promise.all([getCategories(), getTags()])
      .then(([loadedCategories, loadedTags]) => {
        setCategories(loadedCategories);
        setAllTags(loadedTags);
      })
      .catch(setError);
  }, []);

  const handleTagToggle = (tagId) => {
    setTagIds((previous) =>
      previous.includes(tagId) ? previous.filter((id) => id !== tagId) : [...previous, tagId],
    );
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setIsSaving(true);
    setError(null);
    try {
      const saved = await updateDocumentMetadata(documentId, {
        categoryId: categoryId ? Number(categoryId) : null,
        tagIds,
      });
      onSaved(saved);
    } catch (saveError) {
      setError(saveError);
      setIsSaving(false);
    }
  };

  return (
    <form className="card form" onSubmit={handleSubmit}>
      <label className="field">
        <span className="field-label">분류</span>
        <select
          name="categoryId"
          className="input"
          value={categoryId}
          onChange={(event) => setCategoryId(event.target.value)}
          disabled={isSaving}
        >
          <option value="">미지정</option>
          {categories.map((item) => (
            <option key={item.id} value={item.id}>
              {item.name}
            </option>
          ))}
        </select>
      </label>
      <fieldset className="field tag-options" disabled={isSaving}>
        <legend className="field-label">태그</legend>
        {allTags.length === 0 ? (
          <span className="field-help">
            등록된 태그가 없습니다. <Link to="/catalog">분류·태그 관리</Link>에서 먼저 등록해 주세요.
          </span>
        ) : (
          allTags.map((tag) => (
            <label key={tag.id} className="tag-option">
              <input
                type="checkbox"
                name="tagIds"
                checked={tagIds.includes(tag.id)}
                onChange={() => handleTagToggle(tag.id)}
              />
              {tag.name}
            </label>
          ))
        )}
      </fieldset>
      <ErrorMessage error={error} />
      <div className="form-actions">
        <button type="button" className="button" onClick={onCancel} disabled={isSaving}>
          취소
        </button>
        <button type="submit" className="button button-primary" disabled={isSaving}>
          {isSaving ? "저장 중…" : "저장"}
        </button>
      </div>
    </form>
  );
}

export default MetadataEditor;
