import { Link } from "react-router-dom";
import PageHeader from "../components/PageHeader.jsx";

function NotFoundPage() {
  return (
    <section>
      <PageHeader title="페이지를 찾을 수 없습니다" />
      <Link to="/">문서 목록으로 이동</Link>
    </section>
  );
}

export default NotFoundPage;
