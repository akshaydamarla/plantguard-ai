const paths = {
  overview: <><path d="M3 3h7v7H3z" /><path d="M14 3h7v5h-7zM14 12h7v9h-7zM3 14h7v7H3z" /></>,
  production: <><path d="M3 21V9l5 3V8l5 4V5h4l4 4v12z" /><path d="M7 17h2m3 0h2m3 0h2" /></>,
  prediction: <><path d="M4 19V5m0 14h17" /><path d="m7 15 4-5 3 2 5-7" /><path d="M16 5h3v3" /></>,
  risk: <><path d="m12 3 9 17H3z" /><path d="M12 9v4m0 3h.01" /></>,
  machine: <><rect x="3" y="6" width="18" height="13" rx="2" /><path d="M8 6V4h8v2M7 19v2m10-2v2M8 12h.01M12 12h.01M16 12h.01M9 16h6" /></>,
  materials: <><path d="m4 7 8-4 8 4-8 4z" /><path d="m4 7 8 4v10l-8-4zM20 7l-8 4v10l8-4z" /></>,
  quality: <><path d="m12 3 2.7 2 3.4-.2.5 3.3 2.4 2.5-1.6 3 .6 3.3-3.1 1.4-1.7 2.9-3.2-.9-3.2.9-1.7-2.9L4 16.9l.6-3.3-1.6-3 2.4-2.5.5-3.3 3.4.2z" /><path d="m9 12 2 2 4-4" /></>,
  workforce: <><circle cx="9" cy="8" r="3" /><path d="M3 20v-1a6 6 0 0 1 12 0v1z" /><path d="M16 5a3 3 0 0 1 0 6m2 3a5 5 0 0 1 3 5v1h-3" /></>,
  planning: <><rect x="3" y="4" width="18" height="17" rx="2" /><path d="M16 2v4M8 2v4M3 9h18m-14 4h3m-3 4h7" /></>,
  alerts: <><path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" /><path d="M10 21h4" /></>,
  recommendations: <><path d="M9 18h6m-5 3h4m-2-19a7 7 0 0 0-4 12.7c.5.3 1 1 1 1.3h6c0-.3.5-1 1-1.3A7 7 0 0 0 12 2z" /><path d="M12 6v4m-2-2h4" /></>,
  reports: <><path d="M5 3h10l4 4v14H5z" /><path d="M14 3v5h5M8 13h8m-8 4h8" /></>,
  settings: <><circle cx="12" cy="12" r="3" /><path d="m19.4 15 .1.1 1.4 1.1-1.4 2.4-1.7-.7a8 8 0 0 1-1.7 1l-.3 1.8h-2.8l-.3-1.8a8 8 0 0 1-1.7-1l-1.7.7-1.4-2.4 1.4-1.1a7 7 0 0 1 0-2l-1.4-1.1 1.4-2.4 1.7.7a8 8 0 0 1 1.7-1l.3-1.8h2.8l.3 1.8a8 8 0 0 1 1.7 1l1.7-.7 1.4 2.4-1.4 1.1a7 7 0 0 1 0 2z" /></>,
  search: <><circle cx="10.8" cy="10.8" r="6.8" /><path d="m16 16 4 4" /></>,
  chevron: <path d="m7 10 5 5 5-5" />,
  arrow: <><path d="M7 17 17 7M7 7h10v10" /></>,
  check: <path d="m5 12 4 4L19 6" />,
  close: <path d="m6 6 12 12M18 6 6 18" />,
  sun: <><circle cx="12" cy="12" r="4" /><path d="M12 2v2m0 16v2M4.93 4.93l1.42 1.42m11.3 11.3 1.42 1.42M2 12h2m16 0h2M4.93 19.07l1.42-1.42m11.3-11.3 1.42-1.42" /></>,
  moon: <path d="M20.5 15.5A8.5 8.5 0 0 1 8.5 3.5 8.7 8.7 0 1 0 20.5 15.5Z" />,
  menu: <><path d="M4 6h16M4 12h16M4 18h16" /></>,
  download: <><path d="M12 3v12m-5-5 5 5 5-5" /><path d="M4 18v3h16v-3" /></>,
  filter: <><path d="M4 5h16M7 12h10m-7 7h4" /></>,
  clock: <><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></>,
};

export default function Icon({ name, size = 18, strokeWidth = 1.7, className = "" }) {
  return (
    <svg
      className={className}
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={strokeWidth}
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {paths[name] || paths.overview}
    </svg>
  );
}
