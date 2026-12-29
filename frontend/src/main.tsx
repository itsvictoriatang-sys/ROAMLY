import { StrictMode } from "react";
import { createRoot } from "react-dom/client";

import { ConfigProvider } from "antd";

import "antd/dist/reset.css";
import "./index.css";

import App from "./App";

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <ConfigProvider
      theme={{
        token: {
          colorPrimary: "#2563eb",
          borderRadius: 8,
          fontFamily:
            'Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif',
          colorBgLayout: "#f5f7fb",
        },
      }}
    >
      <App />
    </ConfigProvider>
  </StrictMode>,
);
