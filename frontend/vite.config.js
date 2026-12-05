import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// 개발 서버에서 /api 요청을 백엔드로 넘겨 CORS 설정 없이 호출한다 (CODE_REPORT E-4).
// 여러 세션이 동시에 서버를 띄울 때 서로의 백엔드로 요청이 새지 않도록 대상 주소를 환경변수로 바꿀 수 있게 한다.
const API_TARGET = process.env.DOCUMIND_API_TARGET ?? "http://localhost:8080";

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/api": API_TARGET,
    },
  },
});
