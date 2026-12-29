import { Outlet, ScrollRestoration, useLocation } from "react-router";
import { currentReader } from "../reader";
import { useUser } from "../user";
import { About } from "./About";
import { Header } from "./Header";
import { SideMenu } from "./Menu";
import { SignUpPanel } from "./SignUpPanel";

const accountPages = ["/login", "/signup"];

export function Layout() {
  const { user } = useUser();
  const { pathname } = useLocation();
  const askToSignUp = user === null && !accountPages.includes(pathname);
  return (
    <>
      <Header />
      {/* Out of sight until we know who is reading, because that moves the columns */}
      <div className={user === undefined ? "columns invisible" : "columns"}>
        {user && <SideMenu />}
        {askToSignUp && <SignUpPanel />}
        <div className="content">
          <main>
            {/* A new key makes the page start afresh for the new reader */}
            <Outlet key={currentReader()} />
          </main>
          <aside className="panel about">
            <About />
          </aside>
        </div>
      </div>
      <ScrollRestoration />
    </>
  );
}
