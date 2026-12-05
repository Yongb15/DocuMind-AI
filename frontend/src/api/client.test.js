// FIX-004: 백엔드에 닿지 못한 경우와 백엔드가 보낸 오류를 구분해 안내하는지 확인한다.
// 별도 테스트 라이브러리 없이 Node 내장 테스트 도구(node:test)로 실행한다: npm test
import assert from "node:assert/strict";
import { afterEach, test } from "node:test";
import { ApiError, request, UNREACHABLE_CODE, UNREACHABLE_MESSAGE } from "./client.js";

const originalFetch = globalThis.fetch;

afterEach(() => {
  globalThis.fetch = originalFetch;
});

function respondWith(status, bodyText) {
  globalThis.fetch = async () => new Response(bodyText, { status });
}

async function captureError(promise) {
  try {
    await promise;
  } catch (error) {
    return error;
  }
  assert.fail("오류가 나야 합니다");
}

test("네트워크 오류(서버 꺼짐)는 연결 불가 안내", async () => {
  globalThis.fetch = async () => {
    throw new TypeError("Failed to fetch");
  };
  const error = await captureError(request("/documents"));
  assert.ok(error instanceof ApiError);
  assert.equal(error.code, UNREACHABLE_CODE);
  assert.equal(error.message, UNREACHABLE_MESSAGE);
});

for (const status of [502, 503, 504]) {
  test(`본문 없는 ${status}(개발 서버 프록시)는 연결 불가 안내`, async () => {
    respondWith(status, "");
    const error = await captureError(request("/documents"));
    assert.equal(error.code, UNREACHABLE_CODE);
    assert.equal(error.status, status);
  });
}

test("JSON이 아닌 502 본문(프록시 HTML 등)도 연결 불가 안내", async () => {
  respondWith(502, "<html>Bad Gateway</html>");
  const error = await captureError(request("/documents"));
  assert.equal(error.code, UNREACHABLE_CODE);
});

test("빈 본문 오류는 상태 코드와 관계없이 연결 불가 안내", async () => {
  respondWith(500, "");
  const error = await captureError(request("/documents"));
  assert.equal(error.code, UNREACHABLE_CODE);
});

test("백엔드의 AI 오류(502 AI_ERROR, 504 AI_TIMEOUT)는 서버 메시지를 그대로 보여 준다", async () => {
  respondWith(502, JSON.stringify({ code: "AI_ERROR", message: "AI 호출에 실패했습니다." }));
  const aiError = await captureError(request("/documents/1/summary", { method: "POST" }));
  assert.equal(aiError.code, "AI_ERROR");
  assert.equal(aiError.message, "AI 호출에 실패했습니다.");

  respondWith(504, JSON.stringify({ code: "AI_TIMEOUT", message: "AI 응답 시간이 초과되었습니다." }));
  const timeout = await captureError(request("/documents/1/summary", { method: "POST" }));
  assert.equal(timeout.code, "AI_TIMEOUT");
});

test("일반 업무 오류(400·404)는 서버 메시지를 그대로 보여 준다", async () => {
  respondWith(404, JSON.stringify({ code: "DOCUMENT_NOT_FOUND", message: "문서를 찾을 수 없습니다." }));
  const error = await captureError(request("/documents/999"));
  assert.equal(error.code, "DOCUMENT_NOT_FOUND");
  assert.equal(error.status, 404);
});

test("본문이 JSON이지만 code가 없는 오류는 HTTP 상태로 안내한다", async () => {
  respondWith(400, JSON.stringify({ error: "bad" }));
  const error = await captureError(request("/documents"));
  assert.equal(error.code, "UNKNOWN_ERROR");
  assert.equal(error.message, "요청에 실패했습니다. (HTTP 400)");
});

test("정상 응답은 JSON 본문을 돌려준다", async () => {
  respondWith(200, JSON.stringify({ items: [] }));
  assert.deepEqual(await request("/documents"), { items: [] });
});
