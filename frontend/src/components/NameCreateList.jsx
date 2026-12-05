import { useState } from "react";
import ErrorMessage from "./ErrorMessage.jsx";

const MAX_NAME_LENGTH = 50;

// 분류와 태그는 "이름 등록 + 목록"이라는 같은 화면 구조라 하나의 컴포넌트로 쓴다
function NameCreateList({ title, items, placeholder, onCreate }) {
  const [name, setName] = useState("");
  const [error, setError] = useState(null);
  const [isSaving, setIsSaving] = useState(false);

  const handleSubmit = async (event) => {
    event.preventDefault();
    const trimmed = name.trim();
    if (!trimmed) {
      setError({ message: "이름을 입력해 주세요." });
      return;
    }

    setIsSaving(true);
    setError(null);
    try {
      await onCreate(trimmed);
      setName("");
    } catch (createError) {
      setError(createError);
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <section className="card">
      <h2 className="card-title">
        {title} <span className="count">{items.length}개</span>
      </h2>
      <form className="inline-form" onSubmit={handleSubmit}>
        <input
          type="text"
          name="name"
          className="input"
          value={name}
          maxLength={MAX_NAME_LENGTH}
          placeholder={placeholder}
          aria-label={`${title} 이름`}
          onChange={(event) => setName(event.target.value)}
          disabled={isSaving}
        />
        <button type="submit" className="button button-primary" disabled={isSaving}>
          등록
        </button>
      </form>
      <ErrorMessage error={error} />
      {items.length === 0 ? (
        <p className="empty">등록된 {title}가 없습니다.</p>
      ) : (
        <ul className="name-list">
          {items.map((item) => (
            <li key={item.id}>{item.name}</li>
          ))}
        </ul>
      )}
    </section>
  );
}

export default NameCreateList;
