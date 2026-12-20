export interface Theme {
  id: string;
  name: string;
  primary: string;
  bg: string;
  /** Card surface and accent, used by the mini app preview on each tile. */
  surface: string;
  tertiary: string;
}

export const themes: Theme[] = [
  { id: "default", name: "Default", primary: "#E8B5EF", bg: "#161217", surface: "#221C24", tertiary: "#F5B7B0" },
  { id: "dynamic", name: "Dynamic", primary: "#D0BCFF", bg: "#1C1B1F", surface: "#26242B", tertiary: "#EFB8C8" },
  { id: "aura", name: "Aura", primary: "#C2C7D6", bg: "#121316", surface: "#1A1C21", tertiary: "#D7C1CF" },
  { id: "cinema", name: "Cinema", primary: "#FFD27A", bg: "#0F0607", surface: "#1A0E10", tertiary: "#FFB64D" },
  { id: "noir", name: "Noir Cinema", primary: "#E6E1D5", bg: "#0A0B0D", surface: "#131518", tertiary: "#D9A940" },
  { id: "glass", name: "Glass", primary: "#F2F2F2", bg: "#000000", surface: "#101012", tertiary: "#9E9E9E" },
  { id: "forest", name: "Forest", primary: "#9BD79C", bg: "#0C1510", surface: "#122019", tertiary: "#E1C16A" },
  { id: "rosegold", name: "Rose Gold", primary: "#F5B4C1", bg: "#1D1114", surface: "#29181C", tertiary: "#E5BE5F" },
  { id: "violet", name: "Violet", primary: "#C9B0FF", bg: "#150E27", surface: "#1F1533", tertiary: "#F0A9DA" },
  { id: "sapphire", name: "Sapphire", primary: "#AEC6FF", bg: "#0A1122", surface: "#101A33", tertiary: "#4EDADA" },
  { id: "sunset", name: "Sunset", primary: "#FFB690", bg: "#1E0E05", surface: "#2C1508", tertiary: "#F2BE3C" },
  { id: "ocean", name: "Ocean", primary: "#70D7EB", bg: "#071416", surface: "#0C1F22", tertiary: "#ACC7FF" },
  { id: "gruvbox", name: "Gruvbox", primary: "#FE8019", bg: "#282828", surface: "#32302F", tertiary: "#83A598" },
  { id: "kanagawa", name: "Kanagawa", primary: "#7E9CD8", bg: "#1F1F28", surface: "#2A2A37", tertiary: "#D27E99" },
  { id: "doom", name: "Doom", primary: "#C678DD", bg: "#282C34", surface: "#31363F", tertiary: "#DA8548" },
  { id: "rosepine", name: "Rosé Pine", primary: "#EBBCBA", bg: "#191724", surface: "#1F1D2E", tertiary: "#C4A7E7" },
];

export const defaultTheme = "cinema";
