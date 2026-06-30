import type { Metadata } from "next";
import "./globals.css";
import { NextAuthProvider } from "@/components/NextAuthProvider";
import Link from "next/link";
import { Activity, Bell } from "lucide-react";
import { Header } from "@/components/Header";

export const metadata: Metadata = {
  title: "Sentinel Dashboard",
  description: "DORA metrics and Developer Operations Intelligence",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en">
      <body className="bg-gray-50 text-gray-900 font-sans antialiased">
        <NextAuthProvider>
          <div className="flex h-screen overflow-hidden">
            {/* Sidebar */}
            <aside className="w-64 bg-white border-r border-gray-200 flex flex-col">
              <div className="h-16 flex items-center px-6 border-b border-gray-200">
                <span className="text-xl font-bold text-indigo-600 tracking-tight">Sentinel</span>
              </div>
              <nav className="flex-1 py-6 px-4 space-y-2">
                <Link href="/dashboard" className="flex items-center gap-3 px-3 py-2 text-gray-700 rounded-md hover:bg-gray-100 font-medium">
                  <Activity className="w-5 h-5 text-gray-500" />
                  Dashboard
                </Link>
                <Link href="/alerts" className="flex items-center gap-3 px-3 py-2 text-gray-700 rounded-md hover:bg-gray-100 font-medium">
                  <Bell className="w-5 h-5 text-gray-500" />
                  Alerts
                </Link>
              </nav>
            </aside>

            {/* Main Content */}
            <div className="flex-1 flex flex-col h-screen overflow-hidden">
              <Header />
              <main className="flex-1 overflow-auto p-8">
                {children}
              </main>
            </div>
          </div>
        </NextAuthProvider>
      </body>
    </html>
  );
}
