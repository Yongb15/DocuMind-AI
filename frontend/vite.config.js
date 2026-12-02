import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// 개발 서버에서 /api 요청을 백엔드(8080)로 넘겨 CORS 설정 없이 호출한다 (CODE_REPORT E-4)
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/api": "http://localhost:8080",
    },
  },
});
