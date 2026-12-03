import { useEffect, useState } from "react";
import { createCategory, createTag, getCategories, getTags } from "../api/catalog.js";
import ErrorMessage from "../components/ErrorMessage.jsx";
import NameCreateList from "../components/NameCreateList.jsx";
import PageHeader from "../components/PageHeader.jsx";

// S-06 분류·태그 관리: 등록과 목록만 제공한다 (삭제·이름 변경은 범위 밖, D-76)
function CatalogPage() {
  const [categories, setCategories] = useState([]);
  const [tags, setTags] = useState([]);
  const [loadError, setLoadError] = useState(null);

  useEffect(() => {
    Promise.all([getCategories(), getTags()])
      .then(([loadedCategories, loadedTags]) => {
        setCategories(loadedCategories);
        setTags(loadedTags);
      })
      .catch(setLoadError);
  }, []);

  const handleCreateCategory = async (name) => {
    const created = await createCategory(name);
    setCategories((previous) => sortByName([...previous, created]));
  };

  const handleCreateTag = async (name) => {
    const created = await createTag(name);
    setTags((previous) => sortByName([...previous, created]));
  };

  return (
    <section>
      <PageHeader
        title="분류·태그 관리"
        description="문서에 지정할 분류와 태그를 등록합니다. 이름은 1~50자이며 대소문자만 다른 중복은 등록할 수 없습니다."
      />
      <ErrorMessage error={loadError} />
      <div className="two-columns">
        <NameCreateList
          title="분류"
          items={categories}
          placeholder="예: 규정"
          onCreate={handleCreateCategory}
        />
        <NameCreateList title="태그" items={tags} placeholder="예: 도서관" onCreate={handleCreateTag} />
      </div>
    </section>
  );
}

function sortByName(items) {
  return [...items].sort((left, right) => left.name.localeCompare(right.name, "ko"));
}

export default CatalogPage;
