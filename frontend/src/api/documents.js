import { getJson, request, sendForm, sendJson } from "./client.js";

export function uploadDocument({ file, title }) {
  const formData = new FormData();
  formData.append("file", file);
  if (title.trim()) {
    formData.append("title", title.trim());
  }
  return sendForm("/documents", formData);
}

export function getDocument(id) {
  return getJson(`/documents/${id}`);
}

// 값이 없는 조건은 보내지 않는다 (서버는 빠진 조건을 적용하지 않음)
export function searchDocuments({ keyword, categoryId, tagId, page, size }) {
  const params = new URLSearchParams();
  if (keyword) {
    params.set("keyword", keyword);
  }
  if (categoryId) {
    params.set("categoryId", categoryId);
  }
  if (tagId) {
    params.set("tagId", tagId);
  }
  params.set("page", String(page ?? 0));
  if (size) {
    params.set("size", String(size));
  }
  return getJson(`/documents?${params.toString()}`);
}

export function generateSummary(id) {
  return request(`/documents/${id}/summary`, { method: "POST" });
}

export function updateDocumentMetadata(id, { categoryId, tagIds }) {
  return sendJson(`/documents/${id}/metadata`, "PATCH", { categoryId, tagIds });
}
