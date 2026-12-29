import type { ReactNode } from "react";

// Our own small set of icons. They take the colour of the text around them, and are
// hidden from screen readers, because the button or link around them has a name.

type Props = { filled?: boolean };

function Icon({ filled, children }: Props & { children: ReactNode }) {
  return (
    <svg className={filled ? "icon icon-filled" : "icon"} viewBox="0 0 20 20" aria-hidden>
      {children}
    </svg>
  );
}

const arrow = "M10 1.9 17.9 9.8H13.1V15a3.1 3.1 0 0 1-6.2 0V9.8H2.1Z";

export const UpvoteIcon = ({ filled }: Props) => (
  <Icon filled={filled}>
    <path d={arrow} />
  </Icon>
);

export const DownvoteIcon = ({ filled }: Props) => (
  <Icon filled={filled}>
    <path d={arrow} transform="rotate(180 10 10)" />
  </Icon>
);

export const CommentIcon = () => (
  <Icon>
    <path d="M2 18.1h8.4A8.1 8.1 0 1 0 2.3 10c0 2 .7 3.8 1.9 5.2Z" />
  </Icon>
);

export const ShareIcon = () => (
  <Icon>
    <path d="M11.6 2.6 18.9 9.4 11.6 16.2V12.6C7.2 12.4 4 13.9 1.5 17.6 1.6 11.4 5.2 6.9 11.6 6.4Z" />
  </Icon>
);

export const HomeIcon = ({ filled }: Props) => (
  <Icon filled={filled}>
    {/* One shape with the door as a gap, so it also reads as a house when filled */}
    <path d="M9.1 2.3 3.2 7.7a1 1 0 0 0-.4.8v7.4c0 .8.7 1.5 1.5 1.5h4.4v-5h2.6v5h4.4c.8 0 1.5-.7 1.5-1.5V8.5a1 1 0 0 0-.4-.8L10.9 2.3a1.4 1.4 0 0 0-1.8 0Z" />
  </Icon>
);

export const CreateIcon = () => (
  <Icon>
    <rect x="2.7" y="2.7" width="14.6" height="14.6" rx="3" />
    <path d="M10 6.6v6.8M6.6 10h6.8" />
  </Icon>
);

export const MenuIcon = () => (
  <Icon>
    <path d="M2.5 4.4h15M2.5 9.4h15M2.5 14.4h15" />
  </Icon>
);

export const SearchIcon = () => (
  <Icon>
    <circle cx="8.7" cy="8.7" r="6.6" />
    <path d="m13.6 13.6 4.6 4.6" />
  </Icon>
);

export const ChevronIcon = () => (
  <Icon>
    <path d="m4 7 6 6 6-6" />
  </Icon>
);

export const CodeIcon = () => (
  <Icon>
    <path d="M6 5 1.6 10 6 15M14 5l4.4 5L14 15M11.4 3.4 8.6 16.6" />
  </Icon>
);

export const LogOutIcon = () => (
  <Icon>
    <path d="M12 6V4.4c0-1-.8-1.8-1.8-1.8H4.4c-1 0-1.8.8-1.8 1.8v11.2c0 1 .8 1.8 1.8 1.8h5.8c1 0 1.8-.8 1.8-1.8V14M7.4 10h10.4M14.6 6.6 18 10l-3.4 3.4" />
  </Icon>
);

export const CirclePlusIcon = () => (
  <Icon>
    <circle cx="10" cy="10" r="8.6" />
    <path d="M10 6.4v7.2M6.4 10h7.2" />
  </Icon>
);

export const CircleMinusIcon = () => (
  <Icon>
    <circle cx="10" cy="10" r="8.6" />
    <path d="M6.4 10h7.2" />
  </Icon>
);

export const BackIcon = () => (
  <Icon>
    <path d="M17 10H3.4M9 4.2 3.2 10 9 15.8" />
  </Icon>
);
