import { useEffect, useState } from "react";
import { NavLink } from "react-router-dom";
import Icon from "./Icon.jsx";
import { useDashboard } from "../../hooks/useDashboard.js";
import { formatRelativeTime } from "../../utils/formatDate.js";

const groups = [
  {
    label: "WORKSPACE",
    items: [
      { path: "/", label: "Overview", icon: "overview" },
      { path: "/production", label: "Production", icon: "production" },
      { path: "/predictions", label: "Risk & AI insights", icon: "prediction" },
      { path: "/risks", label: "Risk prioritization", icon: "risk" },
    ],
  },
  {
    label: "OPERATIONS",
    items: [
      { path: "/machines", label: "Machines", icon: "machine" },
      { path: "/materials", label: "Materials & inventory", icon: "materials" },
      { path: "/quality", label: "Quality", icon: "quality" },
      { path: "/workforce", label: "Workforce & shifts", icon: "workforce" },
      { path: "/planning", label: "Demand & orders", icon: "planning" },
    ],
  },
  {
    label: "DECISION SUPPORT",
    items: [
      { path: "/alerts", label: "Alerts & incidents", icon: "alerts" },
      { path: "/recommendations", label: "Approvals & work orders", icon: "recommendations" },
      { path: "/reports", label: "Reports & analytics", icon: "reports" },
    ],
  },
];

export default function Sidebar({ open, onNavigate }) {
  const {
    plants,
    selectedPlant,
    selectPlant,
    alerts,
    assessments,
    sseStatus,
    lastSyncedAt,
    error,
  } = useDashboard();
  const [plantOpen, setPlantOpen] = useState(false);

  useEffect(() => setPlantOpen(false), [open]);

  const activeAlertsCount = alerts.filter((alert) => alert.status !== "MITIGATED").length;
  const highRiskCount = assessments.filter((a) => a.severity === "HIGH" || a.severity === "CRITICAL").length;

  return (
    <aside className={`sidebar ${open ? "sidebar-open" : ""}`}>
      <NavLink to="/" className="brand" onClick={onNavigate}>
        <span className="brand-mark"><span /></span>
        <span><strong>PLANTGUARD</strong><small>PRODUCTION INTELLIGENCE</small></span>
      </NavLink>

      <button
        className="plant-select"
        type="button"
        aria-expanded={plantOpen}
        onClick={() => setPlantOpen((current) => !current)}
        disabled={plants.length === 0}
      >
        <span className="plant-avatar">
          {selectedPlant?.code ? selectedPlant.code.slice(0, 2).toUpperCase() : "PG"}
        </span>
        <span className="plant-copy">
          <strong>{selectedPlant ? selectedPlant.name : "No plant configured"}</strong>
          <small>{selectedPlant ? (selectedPlant.location || selectedPlant.code) : "Check backend / Settings"}</small>
        </span>
        <Icon name="chevron" size={15} />
      </button>

      {plantOpen && plants.length > 0 && (
        <div className="plant-menu">
          {plants.map((plant) => (
            <button
              key={plant.id}
              className={plant.id === selectedPlant?.id ? "active" : ""}
              onClick={() => {
                selectPlant(plant.id);
                setPlantOpen(false);
              }}
            >
              {plant.name}
              <small>{plant.code} · {plant.location || plant.timezone}</small>
            </button>
          ))}
        </div>
      )}

      <nav className="sidebar-nav" aria-label="Main navigation">
        {groups.map((group) => (
          <div className="nav-group" key={group.label}>
            <p className="nav-group-label">{group.label}</p>
            {group.items.map((item) => {
              const badge =
                item.path === "/alerts"
                  ? String(activeAlertsCount).padStart(2, "0")
                  : item.path === "/predictions"
                    ? String(highRiskCount).padStart(2, "0")
                    : null;
              return (
                <NavLink
                  key={item.path}
                  to={item.path}
                  end={item.path === "/"}
                  onClick={onNavigate}
                  className={({ isActive }) => `nav-link ${isActive ? "nav-link-active" : ""}`}
                >
                  <Icon name={item.icon} size={17} />
                  <span>{item.label}</span>
                  {badge !== null && <span className="nav-count">{badge}</span>}
                </NavLink>
              );
            })}
          </div>
        ))}
      </nav>

      <div className="sidebar-bottom">
        <div className="system-state">
          <span
            className={`live-dot ${
              error || sseStatus === "closed"
                ? "dot-offline"
                : sseStatus === "reconnecting" || sseStatus === "connecting"
                  ? "dot-warning"
                  : ""
            }`}
          />
          <span>
            <strong>
              {error
                ? "API unreachable"
                : sseStatus === "open"
                  ? "SSE stream live"
                  : sseStatus === "reconnecting"
                    ? "SSE reconnecting"
                    : "Connecting..."}
            </strong>
            <small>{lastSyncedAt ? `Synced ${formatRelativeTime(lastSyncedAt)}` : "Waiting for sync"}</small>
          </span>
        </div>
        <NavLink to="/settings" onClick={onNavigate} className={({ isActive }) => `nav-link ${isActive ? "nav-link-active" : ""}`}>
          <Icon name="settings" size={17} /><span>Settings</span>
        </NavLink>
        <div className="sidebar-version">PLANTGUARD AI <span>v1.0.0</span></div>
      </div>
    </aside>
  );
}
