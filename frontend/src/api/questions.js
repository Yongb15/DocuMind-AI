import { getJson, sendJson } from "./client.js";

export function askQuestion({ question, documentId }) {
  return sendJson("/questions", "POST", { question, documentId: documentId ? Number(documentId) : null });
}

export function getQuestionHistory({ documentId, page }) {
  const params = new URLSearchParams();
  if (documentId) {
    params.set("documentId", documentId);
  }
  params.set("page", String(page ?? 0));
  return getJson(`/questions?${params.toString()}`);
}

export function getQuestion(id) {
  return getJson(`/questions/${id}`);
}
