// 백엔드 오류 응답 {code, message}를 화면에서 구분해 보여 주기 위한 오류 타입
export class ApiError extends Error {
  constructor(status, code, message) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

export const UNREACHABLE_CODE = "SERVER_UNREACHABLE";
export const UNREACHABLE_MESSAGE = "서버에 연결할 수 없습니다. 백엔드 실행 상태를 확인해 주세요.";

// 개발 서버(Vite)는 백엔드가 꺼져 있으면 본문 없이 502를 돌려준다. 백엔드 자신의 AI 오류(502 AI_ERROR,
// 504 AI_TIMEOUT)는 {code, message} 본문이 있으므로, 오류 코드가 없을 때만 "연결 불가"로 본다 (FIX-004).
const GATEWAY_STATUSES = [502, 503, 504];

function isUnreachable(status, text, body) {
  if (body?.code) {
    return false;
  }
  return GATEWAY_STATUSES.includes(status) || !text;
}

export async function request(path, options = {}) {
  let response;
  try {
    response = await fetch(`/api${path}`, options);
  } catch {
    throw new ApiError(0, UNREACHABLE_CODE, UNREACHABLE_MESSAGE);
  }

  const text = await response.text();
  const body = text ? parseJson(text) : null;

  if (!response.ok) {
    if (isUnreachable(response.status, text, body)) {
      throw new ApiError(response.status, UNREACHABLE_CODE, UNREACHABLE_MESSAGE);
    }
    const code = body?.code ?? "UNKNOWN_ERROR";
    const message = body?.message ?? `요청에 실패했습니다. (HTTP ${response.status})`;
    throw new ApiError(response.status, code, message);
  }
  return body;
}

export function getJson(path) {
  return request(path);
}

export function sendJson(path, method, data) {
  return request(path, {
    method,
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
}

export function sendForm(path, formData) {
  // multipart 경계값은 브라우저가 정하므로 Content-Type을 직접 넣지 않는다
  return request(path, { method: "POST", body: formData });
}

function parseJson(text) {
  try {
    return JSON.parse(text);
  } catch {
    return null;
  }
}
