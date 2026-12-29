import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";

export default defineConfig({
  plugins: [react()],
  // The Clojure app serves this folder
  build: { outDir: "../target/site/public", emptyOutDir: true },
  // In development, Vite serves the page and passes API requests to the app
  server: { proxy: { "/api": "http://127.0.0.1:8080" } },
  css: {
    preprocessorOptions: {
      // Bootstrap 5 still uses Sass features that are due to be removed
      scss: { quietDeps: true, silenceDeprecations: ["import"] },
    },
  },
});
