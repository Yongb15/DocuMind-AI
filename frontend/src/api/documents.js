import { getJson, sendForm } from "./client.js";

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
