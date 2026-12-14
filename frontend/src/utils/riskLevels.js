import { RISK_TYPE_LABELS } from "./constants.js";

export function formatEnumLabel(value) {
  if (!value) return "—";
  const str = String(value).replace(/_/g, " ").toLowerCase();
  return str.charAt(0).toUpperCase() + str.slice(1);
}

export function mapRiskTypeCategory(riskType) {
  return RISK_TYPE_LABELS[riskType] || formatEnumLabel(riskType);
}

export function severityWeight(severity) {
  switch (String(severity || "").toUpperCase()) {
    case "CRITICAL":
      return 4;
    case "HIGH":
      return 3;
    case "MEDIUM":
      return 2;
    default:
      return 1;
  }
}
