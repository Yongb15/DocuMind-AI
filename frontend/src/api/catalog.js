import { getJson, sendJson } from "./client.js";

export function getCategories() {
  return getJson("/categories");
}

export function createCategory(name) {
  return sendJson("/categories", "POST", { name });
}

export function getTags() {
  return getJson("/tags");
}

export function createTag(name) {
  return sendJson("/tags", "POST", { name });
}
