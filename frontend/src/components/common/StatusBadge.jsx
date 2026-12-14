const statusClass = (value) => {
  const status = String(value || "").toLowerCase().replace(/[\s_]+/g, "-");
  if ([
    "critical", "at-risk", "shortage-risk", "open", "overdue",
    "down", "fail", "escalated", "rejected", "suspect", "invalid",
  ].includes(status)) {
    return "critical";
  }
  if ([
    "high", "medium", "watch", "reorder", "acknowledged", "in-progress",
    "maintenance", "warning", "pending", "pending-approval", "triaged", "detected", "on-hold",
  ].includes(status)) {
    return "warning";
  }
  if ([
    "low", "healthy", "on-track", "resolved", "completed", "running",
    "pass", "mitigated", "approved", "valid", "active", "present",
  ].includes(status)) {
    return "good";
  }
  return "neutral";
};

export default function StatusBadge({ children, status }) {
  const value = status || children;
  return (
    <span className={`status-badge status-${statusClass(value)}`}>
      <span className="status-dot" />
      {children}
    </span>
  );
}
