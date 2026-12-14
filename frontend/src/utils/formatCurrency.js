export function formatCurrency(amount, currency = "USD", { compact = false } = {}) {
  const numeric = Number(amount ?? 0);
  if (!Number.isFinite(numeric)) return "$0";
  try {
    return new Intl.NumberFormat("en-US", {
      style: "currency",
      currency: currency || "USD",
      notation: compact && Math.abs(numeric) >= 1000 ? "compact" : "standard",
      maximumFractionDigits: compact && Math.abs(numeric) >= 1000 ? 1 : 0,
    }).format(numeric);
  } catch {
    return `$${numeric.toLocaleString()}`;
  }
}
