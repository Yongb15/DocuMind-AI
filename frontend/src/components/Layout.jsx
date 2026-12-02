import { NavLink, Outlet } from "react-router-dom";

const MENUS = [
  { to: "/", label: "문서 목록", end: true },
  { to: "/documents/new", label: "문서 등록" },
  { to: "/qna", label: "질의응답" },
  { to: "/history", label: "질의 이력" },
  { to: "/catalog", label: "분류·태그" },
];

function Layout() {
  return (
    <div className="layout">
      <header className="header">
        <NavLink to="/" className="brand">
          DocuMind AI
        </NavLink>
        <nav className="nav">
          {MENUS.map((menu) => (
            <NavLink
              key={menu.to}
              to={menu.to}
              end={menu.end}
              className={({ isActive }) => (isActive ? "nav-link active" : "nav-link")}
            >
              {menu.label}
            </NavLink>
          ))}
        </nav>
      </header>
      <main className="main">
        <Outlet />
      </main>
    </div>
  );
}

export default Layout;
