import { sendJson } from "./client.js";

export function askQuestion({ question, documentId }) {
  return sendJson("/questions", "POST", { question, documentId: documentId ? Number(documentId) : null });
}
