import { useEffect, useRef, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import Icon from "./Icon.jsx";
import { useDashboard } from "../../hooks/useDashboard.js";
import { ROLE_OPTIONS } from "../../utils/constants.js";

const titles = {
  "/": ["PlantGuard command center", "Live operational intelligence and disruption early warnings."],
  "/production": ["Production monitoring", "Live output and line performance across the selected plant."],
  "/predictions": ["Risk & AI insights", "Deterministic risk assessments paired with advisory AI playbooks."],
  "/risks": ["Risk prioritization", "Focus attention on the exposures with the highest business impact."],
  "/machines": ["Machine monitoring", "Asset health, live sensor telemetry, and risk evaluation."],
  "/materials": ["Materials & inventory", "Stock coverage, reorder points, and supplier exposure."],
  "/quality": ["Quality monitoring", "Process stability, inspection outcomes, and defect tracking."],
  "/workforce": ["Workforce & shifts", "Shift coverage, operator assignments, and shift notes."],
  "/planning": ["Demand & production orders", "Track active orders, due dates, and completion status."],
  "/alerts": ["Alerts & incidents", "Review, acknowledge, triage, approve, and resolve disruption events."],
  "/recommendations": ["Approvals & work orders", "Human-approved mitigation actions and maintenance execution."],
  "/reports": ["Reports & analytics", "Operational scorecard derived from live plant state."],
  "/settings": ["Settings", "Manage workspace role, alert thresholds, and simulator controls."],
};

export default function Navbar({ theme, role, onRoleChange, onThemeToggle, query, onQueryChange, onMenuClick }) {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const searchRef = useRef(null);
  const [profileOpen, setProfileOpen] = useState(false);
  const { selectedPlant, sseStatus, error } = useDashboard();
  const [title, subtitle] = titles[pathname] || titles["/"];

  useEffect(() => {
    function handleShortcut(event) {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
        event.preventDefault();
        searchRef.current?.focus();
      }
    }
    window.addEventListener("keydown", handleShortcut);
    return () => window.removeEventListener("keydown", handleShortcut);
  }, []);

  useEffect(() => setProfileOpen(false), [pathname]);

  const connectionLabel = error
    ? "Offline"
    : sseStatus === "open"
      ? "Live"
      : sseStatus === "reconnecting"
        ? "Reconnecting"
        : "Connecting";

  return (
    <header className="topbar">
      <button className="icon-button mobile-menu" onClick={onMenuClick} aria-label="Open navigation">
        <Icon name="menu" />
      </button>
      <div className="page-heading">
        <p className="breadcrumb">
          {(selectedPlant?.code || "NO PLANT").toUpperCase()} <span>/</span> {role.toUpperCase()}
        </p>
        <h1>{title}</h1>
        <p className="page-subtitle">{subtitle}</p>
      </div>
      <div className="topbar-actions">
        <label className="search-box">
          <Icon name="search" size={17} />
          <input
            ref={searchRef}
            value={query}
            onChange={(event) => onQueryChange(event.target.value)}
            placeholder="Search anything..."
            aria-label="Search current view"
          />
          <kbd>Ctrl K</kbd>
        </label>
        <span className="topbar-divider" />
        <div className="connection-status" title={`SSE status: ${sseStatus}`}>
          <span className={`live-dot ${error ? "dot-offline" : sseStatus !== "open" ? "dot-warning" : ""}`} />
          <span>{connectionLabel}</span>
        </div>
        <button
          className="icon-button theme-toggle"
          onClick={onThemeToggle}
          aria-label={`Switch to ${theme === "dark" ? "light" : "dark"} mode`}
          title={`Switch to ${theme === "dark" ? "light" : "dark"} mode`}
        >
          <Icon name={theme === "dark" ? "sun" : "moon"} size={18} />
        </button>
        <div className="profile-control">
          <button
            className="profile-button"
            aria-label="Open profile menu"
            aria-expanded={profileOpen}
            onClick={() => setProfileOpen((open) => !open)}
          >
            <span className="profile-avatar">PG</span>
            <span className="profile-text">
              <strong>Operations Demo</strong>
              <small>{role}</small>
            </span>
            <Icon name="chevron" size={14} />
          </button>
          {profileOpen && (
            <div className="profile-menu">
              {ROLE_OPTIONS.map((option) => (
                <button
                  key={option}
                  onClick={() => {
                    onRoleChange(option);
                    setProfileOpen(false);
                  }}
                >
                  <Icon name="workforce" size={14} />
                  {option}{role === option ? " ✓" : ""}
                </button>
              ))}
              <button onClick={() => navigate("/settings")}>
                <Icon name="settings" size={14} /> Workspace settings
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
