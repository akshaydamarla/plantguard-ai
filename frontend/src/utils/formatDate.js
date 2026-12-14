export function formatRelativeTime(isoString) {
  if (!isoString) return "—";
  const timestamp = Date.parse(isoString);
  if (Number.isNaN(timestamp)) return "—";

  const diffSeconds = Math.round((Date.now() - timestamp) / 1000);
  if (diffSeconds < 0) {
    const absMins = Math.round(Math.abs(diffSeconds) / 60);
    return absMins < 60 ? `in ${absMins}m` : `in ${Math.round(absMins / 60)}h`;
  }
  if (diffSeconds < 45) return "Just now";
  const diffMins = Math.floor(diffSeconds / 60);
  if (diffMins < 60) return `${diffMins} min ago`;
  const diffHours = Math.floor(diffMins / 60);
  if (diffHours < 24) return `${diffHours} hr${diffHours > 1 ? "s" : ""} ago`;
  const diffDays = Math.floor(diffHours / 24);
  return `${diffDays}d ago`;
}

export function formatDateTime(isoString) {
  if (!isoString) return "—";
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return "—";
  return new Intl.DateTimeFormat("en-US", {
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(date);
}
