export const productionLines = [
  { id: "LN-01", name: "Assembly line 01", product: "Drive unit X4", status: "On track", actual: 842, target: 900, efficiency: 93.6, risk: "Low", shift: "Day · A" },
  { id: "LN-02", name: "Welding line 02", product: "Chassis frame C2", status: "Watch", actual: 716, target: 840, efficiency: 85.2, risk: "Medium", shift: "Day · A" },
  { id: "LN-03", name: "Assembly line 03", product: "Drive unit X4", status: "At risk", actual: 604, target: 880, efficiency: 68.6, risk: "Critical", shift: "Day · A" },
  { id: "LN-04", name: "Machining line 04", product: "Pump housing P1", status: "On track", actual: 788, target: 820, efficiency: 96.1, risk: "Low", shift: "Day · B" },
  { id: "LN-05", name: "Packaging line 01", product: "Drive unit X4", status: "On track", actual: 658, target: 700, efficiency: 94.0, risk: "Low", shift: "Day · B" },
  { id: "LN-06", name: "Packaging line 02", product: "Pump housing P1", status: "Watch", actual: 543, target: 660, efficiency: 82.3, risk: "Medium", shift: "Day · B" },
];

export const machines = [
  { id: "MC-031", name: "Hydraulic press 03B", line: "Assembly line 03", health: 42, temperature: "86°C", vibration: "7.8 mm/s", status: "At risk", service: "Overdue 6 days" },
  { id: "MC-012", name: "Welding robot W-12", line: "Welding line 02", health: 68, temperature: "79°C", vibration: "5.2 mm/s", status: "Watch", service: "Due in 2 days" },
  { id: "MC-044", name: "CNC spindle M-04", line: "Machining line 04", health: 94, temperature: "62°C", vibration: "2.1 mm/s", status: "Healthy", service: "Due in 18 days" },
  { id: "MC-018", name: "Conveyor drive C-18", line: "Assembly line 01", health: 89, temperature: "58°C", vibration: "2.8 mm/s", status: "Healthy", service: "Due in 24 days" },
  { id: "MC-027", name: "Palletizer P-27", line: "Packaging line 02", health: 73, temperature: "71°C", vibration: "4.4 mm/s", status: "Watch", service: "Due in 5 days" },
];

export const materials = [
  { id: "MAT-008", name: "M8 fastener set", line: "Assembly 01, 03", stock: 1240, reorder: 1800, cover: "1.4 days", supplier: "NexGen Components", status: "Shortage risk" },
  { id: "MAT-014", name: "Aluminium housing", line: "Machining 04", stock: 3260, reorder: 2000, cover: "4.8 days", supplier: "MetalWorks Ltd.", status: "Healthy" },
  { id: "MAT-021", name: "Copper winding", line: "Assembly 01", stock: 870, reorder: 900, cover: "2.1 days", supplier: "Allied Materials", status: "Reorder" },
  { id: "MAT-033", name: "Weld wire 1.2mm", line: "Welding 02", stock: 2150, reorder: 1600, cover: "3.6 days", supplier: "ArcSupply Co.", status: "Healthy" },
  { id: "MAT-041", name: "Protective carton", line: "Packaging 01, 02", stock: 960, reorder: 1200, cover: "1.8 days", supplier: "Packline Group", status: "Reorder" },
];

export const disruptionPredictions = [
  {
    id: "P-1048", category: "Machine", risk: "Critical", confidence: 89, title: "Hydraulic press failure likely within 6 hours",
    line: "Assembly line 03", impact: "$42,600 · 310 units", factor: "Pressure drift is 18% above baseline; vibration has increased for 4 consecutive readings.",
    drivers: ["Pressure drift +18%", "Vibration 7.8 mm/s", "Bearing service overdue 6 days"],
    action: "Inspect pump seals and bearing alignment during the next 20-minute changeover. Stage spare kit SK-14.",
  },
  {
    id: "P-1047", category: "Material", risk: "High", confidence: 76, title: "Fastener shortage may halt assembly",
    line: "Assembly lines 01 & 03", impact: "$18,200 · 145 units", factor: "Available stock covers 1.4 production days against a 4-day supplier lead time.",
    drivers: ["1.4 days stock cover", "Demand forecast +16%", "Open PO delivery in 4 days"],
    action: "Expedite 2,000 units from the alternate supplier; rebalance 600 units from Plant 2.",
  },
  {
    id: "P-1045", category: "Quality", risk: "Medium", confidence: 58, title: "Housing dimensional drift on current batch",
    line: "Machining line 04", impact: "$12,800 · 92 units", factor: "Three consecutive measurements are trending toward the upper tolerance limit.",
    drivers: ["3 readings outside control band", "Tool life 91%", "Inspection queue +22 min"],
    action: "Replace insert at the next cycle, then run a first-piece CMM check before releasing the batch.",
  },
  {
    id: "P-1044", category: "Workforce", risk: "Medium", confidence: 52, title: "Night shift staffing below safe coverage",
    line: "Packaging line 02", impact: "$9,600 · 74 units", factor: "Two planned operators are unavailable and only one qualified backup is rostered.",
    drivers: ["2 operator absences", "1 qualified backup", "Changeover at 22:00"],
    action: "Assign a cross-trained operator from Packaging 01 and confirm supervisor coverage before handover.",
  },
  {
    id: "P-1042", category: "Demand", risk: "Low", confidence: 34, title: "Order mix may exceed Friday capacity",
    line: "Assembly lines 01 & 03", impact: "$6,400 · 48 units", factor: "A 12% uplift in priority orders overlaps with planned maintenance on line 03.",
    drivers: ["Priority orders +12%", "Maintenance window 2.5 hours", "Capacity buffer 6%"],
    action: "Move the maintenance window to second shift and reserve 90 minutes of line 01 capacity.",
  },
];

export const weeklyProduction = [
  { day: "Mon", actual: 78, planned: 84 },
  { day: "Tue", actual: 86, planned: 85 },
  { day: "Wed", actual: 81, planned: 86 },
  { day: "Thu", actual: 91, planned: 88 },
  { day: "Fri", actual: 74, planned: 87 },
  { day: "Sat", actual: 88, planned: 82 },
  { day: "Sun", actual: 83, planned: 84 },
];