import { Route, Routes } from "react-router-dom";
import Layout from "./components/Layout.jsx";
import CatalogPage from "./pages/CatalogPage.jsx";
import DocumentDetailPage from "./pages/DocumentDetailPage.jsx";
import DocumentListPage from "./pages/DocumentListPage.jsx";
import DocumentUploadPage from "./pages/DocumentUploadPage.jsx";
import HistoryDetailPage from "./pages/HistoryDetailPage.jsx";
import HistoryPage from "./pages/HistoryPage.jsx";
import NotFoundPage from "./pages/NotFoundPage.jsx";
import QnaPage from "./pages/QnaPage.jsx";

// 화면 흐름도(03 설계서 그림 3): 문서 목록이 시작 화면
function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<DocumentListPage />} />
        <Route path="documents/new" element={<DocumentUploadPage />} />
        <Route path="documents/:id" element={<DocumentDetailPage />} />
        <Route path="qna" element={<QnaPage />} />
        <Route path="history" element={<HistoryPage />} />
        <Route path="history/:id" element={<HistoryDetailPage />} />
        <Route path="catalog" element={<CatalogPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}

export default App;
