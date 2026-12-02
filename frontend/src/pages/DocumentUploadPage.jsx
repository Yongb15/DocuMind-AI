import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { uploadDocument } from "../api/documents.js";
import ErrorMessage from "../components/ErrorMessage.jsx";
import PageHeader from "../components/PageHeader.jsx";
import { formatFileSize } from "../utils/format.js";

// 서버 검증(D-75)과 같은 기준으로 먼저 확인해 20MB 파일을 보내기 전에 안내한다
const MAX_FILE_BYTES = 20 * 1024 * 1024;
const ALLOWED_EXTENSIONS = ["pdf", "txt"];

function validateFile(file) {
  if (!file) {
    return { code: "NO_FILE", message: "업로드할 파일을 선택해 주세요." };
  }
  const extension = file.name.includes(".") ? file.name.split(".").pop().toLowerCase() : "";
  if (!ALLOWED_EXTENSIONS.includes(extension)) {
    return { code: "UNSUPPORTED_FILE_TYPE", message: "PDF 또는 TXT 파일만 업로드할 수 있습니다." };
  }
  if (file.size === 0) {
    return { code: "EMPTY_DOCUMENT", message: "빈 파일은 업로드할 수 없습니다." };
  }
  if (file.size > MAX_FILE_BYTES) {
    return { code: "FILE_TOO_LARGE", message: "파일 크기는 20MB 이하만 업로드할 수 있습니다." };
  }
  return null;
}

function DocumentUploadPage() {
  const navigate = useNavigate();
  const [file, setFile] = useState(null);
  const [title, setTitle] = useState("");
  const [error, setError] = useState(null);
  const [isUploading, setIsUploading] = useState(false);

  const handleFileChange = (event) => {
    setFile(event.target.files[0] ?? null);
    setError(null);
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    const validationError = validateFile(file);
    if (validationError) {
      setError(validationError);
      return;
    }

    setIsUploading(true);
    setError(null);
    try {
      const created = await uploadDocument({ file, title });
      navigate(`/documents/${created.id}`);
    } catch (uploadError) {
      setError(uploadError);
      setIsUploading(false);
    }
  };

  return (
    <section>
      <PageHeader
        title="문서 등록"
        description="PDF 또는 TXT 문서를 올리면 텍스트를 추출해 조각으로 저장합니다."
      />
      <form className="card form" onSubmit={handleSubmit}>
        <label className="field">
          <span className="field-label">파일 (PDF·TXT, 20MB 이하)</span>
          <input type="file" name="file" accept=".pdf,.txt" onChange={handleFileChange} disabled={isUploading} />
          {file && (
            <span className="field-help">
              {file.name} · {formatFileSize(file.size)}
            </span>
          )}
        </label>
        <label className="field">
          <span className="field-label">제목 (비우면 파일 이름 사용)</span>
          <input
            type="text"
            name="title"
            className="input"
            value={title}
            maxLength={255}
            placeholder="예: 연차 휴가 규정"
            onChange={(event) => setTitle(event.target.value)}
            disabled={isUploading}
          />
        </label>
        <p className="field-help">
          TXT는 UTF-8로 저장된 파일만 읽을 수 있습니다. 스캔 이미지 PDF는 글자를 추출할 수 없습니다.
        </p>
        <ErrorMessage error={error} />
        <div className="form-actions">
          <button type="submit" className="button button-primary" disabled={isUploading}>
            {isUploading ? "업로드 중…" : "등록"}
          </button>
        </div>
      </form>
    </section>
  );
}

export default DocumentUploadPage;
