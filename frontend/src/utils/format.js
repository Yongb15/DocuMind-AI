export function formatDateTime(value) {
  if (!value) {
    return "";
  }
  return new Date(value).toLocaleString("ko-KR", {
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
  });
}

// 근거 위치 표기 (03 설계서 6절): PDF는 페이지, TXT는 문단 + 문서 내 조각 순번
export function formatLocation(chunk) {
  const position = chunk.page != null ? `${chunk.page}쪽` : `${chunk.paragraph}번째 문단`;
  return `${position} · 조각 #${chunk.sequence}`;
}

export function formatFileSize(bytes) {
  if (bytes < 1024) {
    return `${bytes}B`;
  }
  if (bytes < 1024 * 1024) {
    return `${(bytes / 1024).toFixed(1)}KB`;
  }
  return `${(bytes / (1024 * 1024)).toFixed(1)}MB`;
}
