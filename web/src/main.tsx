import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { createBrowserRouter, RouterProvider } from "react-router";
import { Layout } from "./components/Layout";
import { AccountPage } from "./pages/AccountPage";
import { FeedPage } from "./pages/FeedPage";
import { NotFoundPage } from "./pages/NotFoundPage";
import { PostPage } from "./pages/PostPage";
import { SearchPage } from "./pages/SearchPage";
import { SubmitPage } from "./pages/SubmitPage";
import { UserProvider } from "./user";
import "./theme.scss";

const router = createBrowserRouter([
  {
    element: <Layout />,
    children: [
      { path: "/", element: <FeedPage /> },
      { path: "/posts/:id", element: <PostPage /> },
      { path: "/search", element: <SearchPage /> },
      { path: "/signup", element: <AccountPage key="signup" mode="signup" /> },
      { path: "/login", element: <AccountPage key="login" mode="login" /> },
      { path: "/submit", element: <SubmitPage /> },
      { path: "*", element: <NotFoundPage /> },
    ],
  },
]);

const root = document.getElementById("root");
if (!root) throw new Error("index.html has no #root");
createRoot(root).render(
  <StrictMode>
    <UserProvider>
      <RouterProvider router={router} />
    </UserProvider>
  </StrictMode>,
);
