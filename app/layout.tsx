import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Timera — Make time work for you",
  description: "A calmer way to organize your day, work, and goals.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="en"><body>{children}</body></html>;
}
