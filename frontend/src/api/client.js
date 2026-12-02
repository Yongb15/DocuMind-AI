// 백엔드 오류 응답 {code, message}를 화면에서 구분해 보여 주기 위한 오류 타입
export class ApiError extends Error {
  constructor(status, code, message) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

const NETWORK_ERROR_MESSAGE = "서버에 연결할 수 없습니다. 백엔드가 실행 중인지 확인해 주세요.";

export async function request(path, options = {}) {
  let response;
  try {
    response = await fetch(`/api${path}`, options);
  } catch {
    throw new ApiError(0, "NETWORK_ERROR", NETWORK_ERROR_MESSAGE);
  }

  const text = await response.text();
  const body = text ? parseJson(text) : null;

  if (!response.ok) {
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
