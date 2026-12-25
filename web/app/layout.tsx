import type { Metadata, Viewport } from "next";
import { Baloo_2, Mukta } from "next/font/google";
import { Providers } from "@/components/Providers";
import "./globals.css";

const baloo = Baloo_2({ subsets: ["latin"], weight: ["600", "800"], variable: "--display" });
const mukta = Mukta({ subsets: ["latin"], weight: ["400", "600"], variable: "--body" });

export const metadata: Metadata = {
  title: "NaMoBo: screen time with small learning breaks",
  description: "NaMoBo turns a child's phone time into short learning breaks, read aloud by a friendly voice. For children in Classes 1 to 5.",
};
export const viewport: Viewport = { themeColor: "#f7ebdc" };

export default function Layout({ children }: { children: React.ReactNode }) {
  return <html lang="en" className={`${baloo.variable} ${mukta.variable}`}><body><Providers>{children}</Providers></body></html>;
}
