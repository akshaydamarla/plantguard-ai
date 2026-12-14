import { useEffect, useState } from "react";
import { Outlet, useLocation } from "react-router-dom";
import Sidebar from "../components/common/Sidebar.jsx";
import Navbar from "../components/common/Navbar.jsx";
import Notification from "../components/common/Notification.jsx";
import Icon from "../components/common/Icon.jsx";
import { useDashboard } from "../hooks/useDashboard.js";
import { ROLES } from "../utils/constants.js";

export default function DashboardLayout() {
  const [theme, setTheme] = useState(() => localStorage.getItem("forge-theme") || "dark");
  const [role, setRole] = useState(() => {
    const saved = localStorage.getItem("forge-settings");
    return saved ? JSON.parse(saved).role || ROLES.PLANT_MANAGER : ROLES.PLANT_MANAGER;
  });
  const [query, setQuery] = useState("");
  const [message, setMessage] = useState("");
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [settings, setSettings] = useState(() => {
    const saved = localStorage.getItem("forge-settings");
    return saved ? JSON.parse(saved) : {};
  });
  const location = useLocation();
  const dashboard = useDashboard();

  useEffect(() => {
    setQuery("");
    setSidebarOpen(false);
  }, [location.pathname]);

  useEffect(() => {
    function syncSettings() {
      const saved = localStorage.getItem("forge-settings");
      const parsed = saved ? JSON.parse(saved) : {};
      setSettings(parsed);
      if (parsed.role) {
        setRole(parsed.role);
      }
    }
    window.addEventListener("storage", syncSettings);
    window.addEventListener("forge-settings-change", syncSettings);
    return () => {
      window.removeEventListener("storage", syncSettings);
      window.removeEventListener("forge-settings-change", syncSettings);
    };
  }, []);

  useEffect(() => {
    if (dashboard.liveToast) {
      setMessage(dashboard.liveToast);
      dashboard.setLiveToast("");
    }
  }, [dashboard.liveToast]);

  useEffect(() => {
    if (!message) return undefined;
    const timer = window.setTimeout(() => setMessage(""), 3600);
    return () => window.clearTimeout(timer);
  }, [message]);

  function toggleTheme() {
    const next = theme === "dark" ? "light" : "dark";
    setTheme(next);
    localStorage.setItem("forge-theme", next);
  }

  function updateRole(nextRole) {
    setRole(nextRole);
    const saved = localStorage.getItem("forge-settings");
    const parsed = saved ? JSON.parse(saved) : {};
    localStorage.setItem("forge-settings", JSON.stringify({ ...parsed, role: nextRole }));
    window.dispatchEvent(new Event("forge-settings-change"));
  }

  return (
    <div className={`app-shell ${settings.preferences?.compact ? "compact-tables" : ""}`} data-theme={theme}>
      <Sidebar open={sidebarOpen} onNavigate={() => setSidebarOpen(false)} />
      {sidebarOpen && (
        <button className="sidebar-scrim" onClick={() => setSidebarOpen(false)} aria-label="Close navigation" />
      )}
      <main className="main-shell">
        <Navbar
          theme={theme}
          role={role}
          onRoleChange={updateRole}
          onThemeToggle={toggleTheme}
          query={query}
          onQueryChange={setQuery}
          onMenuClick={() => setSidebarOpen((open) => !open)}
        />
        <div className="content-area">
          {dashboard.error && (
            <div className="risk-priority-note error-banner" role="alert">
              <span className="status-dot status-dot-critical" />
              <div>
                <strong>Backend connection issue</strong>
                <span>{dashboard.error}</span>
              </div>
              <button className="button button-secondary" onClick={() => dashboard.refreshAll()}>
                <Icon name="clock" size={14} /> Retry
              </button>
            </div>
          )}
          <Outlet
            context={{
              ...dashboard,
              query,
              setMessage,
              role,
              setRole: updateRole,
              threshold: settings.threshold || "50",
            }}
          />
        </div>
      </main>
      <Notification message={message} onClose={() => setMessage("")} />
    </div>
  );
}
