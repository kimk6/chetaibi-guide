import React from 'react';

interface IconProps {
  size?: number;
  className?: string;
}

const base = (size: number, className?: string) => ({
  width: size,
  height: size,
  viewBox: '0 0 24 24',
  fill: 'none',
  stroke: 'currentColor',
  strokeWidth: 1.85,
  strokeLinecap: 'round' as const,
  strokeLinejoin: 'round' as const,
  'aria-hidden': true,
  className,
});

export const IconHome: React.FC<IconProps> = ({ size = 20, className }) => (
  <svg {...base(size, className)}><path d="M3 10.5 12 3l9 7.5" /><path d="M5 9.5V20a1 1 0 0 0 1 1h4v-6h4v6h4a1 1 0 0 0 1-1V9.5" /></svg>
);

export const IconMapPin: React.FC<IconProps> = ({ size = 20, className }) => (
  <svg {...base(size, className)}><path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z" /><circle cx="12" cy="10" r="3" /></svg>
);

export const IconMegaphone: React.FC<IconProps> = ({ size = 20, className }) => (
  <svg {...base(size, className)}><path d="m3 11 18-5v12L3 14v-3Z" /><path d="M11.6 16.8a3 3 0 1 1-5.8-1.6" /></svg>
);

export const IconLandmark: React.FC<IconProps> = ({ size = 20, className }) => (
  <svg {...base(size, className)}><line x1="3" y1="22" x2="21" y2="22" /><line x1="6" y1="18" x2="6" y2="11" /><line x1="10" y1="18" x2="10" y2="11" /><line x1="14" y1="18" x2="14" y2="11" /><line x1="18" y1="18" x2="18" y2="11" /><polygon points="12 2 20 7 4 7" /></svg>
);

export const IconInbox: React.FC<IconProps> = ({ size = 20, className }) => (
  <svg {...base(size, className)}><polyline points="22 12 16 12 14 15 10 15 8 12 2 12" /><path d="M5.45 5.11 2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-6l-3.45-6.89A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0-1.79 1.11z" /></svg>
);

export const IconSearch: React.FC<IconProps> = ({ size = 18, className }) => (
  <svg {...base(size, className)}><circle cx="11" cy="11" r="8" /><path d="m21 21-4.3-4.3" /></svg>
);

export const IconRefresh: React.FC<IconProps> = ({ size = 17, className }) => (
  <svg {...base(size, className)}><path d="M21 12a9 9 0 1 1-2.64-6.36L21 8" /><polyline points="21 3 21 8 16 8" /></svg>
);

export const IconSun: React.FC<IconProps> = ({ size = 18, className }) => (
  <svg {...base(size, className)}><circle cx="12" cy="12" r="4" /><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41" /></svg>
);

export const IconMoon: React.FC<IconProps> = ({ size = 18, className }) => (
  <svg {...base(size, className)}><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z" /></svg>
);

export const IconPlus: React.FC<IconProps> = ({ size = 18, className }) => (
  <svg {...base(size, className)}><line x1="12" y1="5" x2="12" y2="19" /><line x1="5" y1="12" x2="19" y2="12" /></svg>
);

export const IconImage: React.FC<IconProps> = ({ size = 18, className }) => (
  <svg {...base(size, className)}><rect x="3" y="3" width="18" height="18" rx="3" /><circle cx="8.5" cy="8.5" r="1.5" /><path d="m21 15-5-5L5 21" /></svg>
);

export const IconBook: React.FC<IconProps> = ({ size = 18, className }) => (
  <svg {...base(size, className)}><path d="M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H20v20H6.5a2.5 2.5 0 0 1 0-5H20" /></svg>
);

export const IconStar: React.FC<IconProps> = ({ size = 16, className }) => (
  <svg {...base(size, className)}><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2" /></svg>
);

export const IconEye: React.FC<IconProps> = ({ size = 16, className }) => (
  <svg {...base(size, className)}><path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z" /><circle cx="12" cy="12" r="3" /></svg>
);

export const IconEyeOff: React.FC<IconProps> = ({ size = 16, className }) => (
  <svg {...base(size, className)}><path d="M9.88 9.88a3 3 0 1 0 4.24 4.24" /><path d="M10.73 5.08A10.43 10.43 0 0 1 12 5c7 0 10 7 10 7a13.16 13.16 0 0 1-1.67 2.68" /><path d="M6.61 6.61A13.526 13.526 0 0 0 2 12s3 7 10 7a9.74 9.74 0 0 0 5.39-1.61" /><line x1="2" y1="2" x2="22" y2="22" /></svg>
);

export const IconCamera: React.FC<IconProps> = ({ size = 16, className }) => (
  <svg {...base(size, className)}><path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z" /><circle cx="12" cy="13" r="4" /></svg>
);

export const IconLogOut: React.FC<IconProps> = ({ size = 17, className }) => (
  <svg {...base(size, className)}><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" /><polyline points="16 17 21 12 16 7" /><line x1="21" y1="12" x2="9" y2="12" /></svg>
);

export const IconCheck: React.FC<IconProps> = ({ size = 16, className }) => (
  <svg {...base(size, className)}><polyline points="20 6 9 17 4 12" /></svg>
);

export const IconX: React.FC<IconProps> = ({ size = 17, className }) => (
  <svg {...base(size, className)}><line x1="18" y1="6" x2="6" y2="18" /><line x1="6" y1="6" x2="18" y2="18" /></svg>
);

export const IconFlag: React.FC<IconProps> = ({ size = 17, className }) => (
  <svg {...base(size, className)}><path d="M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z" /><line x1="4" y1="22" x2="4" y2="15" /></svg>
);
