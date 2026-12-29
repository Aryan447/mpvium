export interface Theme {
  id: string;
  name: string;
  primary: string;
  secondary: string;
  bg: string;
  /** Card surfaceVariant and accents, used by the mini app preview on each tile. */
  surface: string;
  tertiary: string;
  isGlass?: boolean;
}

export const themes: Theme[] = [
  { id: "aura", name: "Aura", primary: "#69E2F5", secondary: "#A8B7F5", bg: "#080A0F", surface: "#171D2B", tertiary: "#F7BFA6" },
  { id: "default", name: "Default", primary: "#E8B5EF", secondary: "#D6C0D6", bg: "#161217", surface: "#2C2430", tertiary: "#F5B7B0" },
  { id: "dynamic", name: "Dynamic", primary: "#D0BCFF", secondary: "#CCC2DC", bg: "#1C1B1F", surface: "#2F2C37", tertiary: "#EFB8C8" },
  { id: "cinema", name: "Cinema", primary: "#FFD27A", secondary: "#FF5147", bg: "#0F0607", surface: "#241114", tertiary: "#FFB64D" },
  { id: "noir", name: "Noir Cinema", primary: "#E6E1D5", secondary: "#9AA3AB", bg: "#0A0B0D", surface: "#1B1E23", tertiary: "#D9A940" },
  { id: "glass", name: "Glass", primary: "#F2F2F2", secondary: "#B3B3B3", bg: "#000000", surface: "#1A1A1E", tertiary: "#9E9E9E", isGlass: true },
  { id: "forest", name: "Forest", primary: "#9BD79C", secondary: "#B3CDBD", bg: "#0C1510", surface: "#1A2E22", tertiary: "#E1C16A" },
  { id: "rosegold", name: "Rose Gold", primary: "#F5B4C1", secondary: "#E2BFB2", bg: "#1D1114", surface: "#331E23", tertiary: "#E5BE5F" },
  { id: "violet", name: "Violet", primary: "#C9B0FF", secondary: "#CBC2DB", bg: "#150E27", surface: "#281B42", tertiary: "#F0A9DA" },
  { id: "sapphire", name: "Sapphire", primary: "#AEC6FF", secondary: "#BCC7DB", bg: "#0A1122", surface: "#172547", tertiary: "#4EDADA" },
  { id: "sunset", name: "Sunset", primary: "#FFB690", secondary: "#FFAAC0", bg: "#1E0E05", surface: "#381B0B", tertiary: "#F2BE3C" },
  { id: "ocean", name: "Ocean", primary: "#70D7EB", secondary: "#B1CCD1", bg: "#071416", surface: "#122C31", tertiary: "#ACC7FF" },
  { id: "gruvbox", name: "Gruvbox", primary: "#FE8019", secondary: "#B8BB26", bg: "#282828", surface: "#3C3836", tertiary: "#83A598" },
  { id: "kanagawa", name: "Kanagawa", primary: "#7E9CD8", secondary: "#957FB8", bg: "#1F1F28", surface: "#363646", tertiary: "#D27E99" },
  { id: "doom", name: "Doom", primary: "#C678DD", secondary: "#51AFEF", bg: "#282C34", surface: "#3A404B", tertiary: "#DA8548" },
  { id: "rosepine", name: "Rosé Pine", primary: "#EBBCBA", secondary: "#9CCFD8", bg: "#191724", surface: "#26233A", tertiary: "#C4A7E7" },
];

export const defaultTheme = "cinema";
