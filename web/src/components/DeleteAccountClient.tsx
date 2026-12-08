"use client";

import { useState } from "react";

const API_BASE_URL =
  process.env.NEXT_PUBLIC_API_URL?.replace(/\/$/, "") ||
  "https://campus-runner-ne5y.onrender.com";

interface UserProfile {
  id: string;
  name: string;
  email: string;
  phone: string | null;
}

export function DeleteAccountClient() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [token, setToken] = useState<string | null>(null);
  const [user, setUser] = useState<UserProfile | null>(null);
  const [confirmText, setConfirmText] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [deleted, setDeleted] = useState(false);

  async function handleLogin(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const res = await fetch(`${API_BASE_URL}/auth/login`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email: email.trim(), password }),
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok || !data.token) {
        setError(data.error || "Invalid email or password.");
        return;
      }
      setToken(data.token);
      setUser(data.user);
    } catch {
      setError("Could not reach the Campus Runner server. Please try again.");
    } finally {
      setLoading(false);
    }
  }

  async function handleDeleteAccount() {
    if (!token || confirmText.trim().toUpperCase() !== "DELETE") return;
    setError(null);
    setLoading(true);
    try {
      const res = await fetch(`${API_BASE_URL}/users/me`, {
        method: "DELETE",
        headers: { Authorization: `Bearer ${token}` },
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        setError(data.error || "Failed to delete account. Please try again.");
        return;
      }
      setDeleted(true);
      setToken(null);
      setUser(null);
    } catch {
      setError("Network error while deleting account. Please try again.");
    } finally {
      setLoading(false);
    }
  }

  if (deleted) {
    return (
      <div className="neo-card p-6 bg-[#86E3CE]/40 space-y-3">
        <h2 className="text-xl font-black text-[#1E1B2E]">Account Permanently Deleted</h2>
        <p className="text-sm text-[#1E1B2E]">
          Your Campus Runner account, profile, active/past runs, requests, and notifications have
          been permanently removed from our servers.
        </p>
      </div>
    );
  }

  if (user && token) {
    return (
      <div className="neo-card p-6 space-y-4">
        <div className="p-4 rounded-xl bg-[#FFF8E7] border-2 border-[#1E1B2E]">
          <p className="text-xs font-bold uppercase tracking-wider text-[#524F5D]">
            Signed in as
          </p>
          <p className="font-black text-lg text-[#1E1B2E] mt-0.5 break-words">{user.name}</p>
          <p className="text-sm text-[#524F5D] break-all">{user.email}</p>
        </div>

        <div className="space-y-2">
          <label className="block text-sm font-bold text-[#1E1B2E]">
            Type <span className="font-mono bg-[#FFCC33] px-1.5 py-0.5 rounded">DELETE</span> to
            confirm permanent deletion:
          </label>
          <input
            type="text"
            value={confirmText}
            onChange={(e) => setConfirmText(e.target.value)}
            placeholder="DELETE"
            className="w-full px-3.5 py-2.5 rounded-xl border-2 border-[#1E1B2E] bg-white font-mono text-sm focus:outline-none focus:ring-2 focus:ring-[#FF7052]"
          />
        </div>

        {error && (
          <p className="text-sm font-bold text-[#DC2626] bg-[#FEE2E2] border-2 border-[#DC2626] rounded-xl px-3 py-2">
            {error}
          </p>
        )}

        <div className="flex flex-col sm:flex-row flex-wrap gap-3">
          <button
            type="button"
            disabled={loading || confirmText.trim().toUpperCase() !== "DELETE"}
            onClick={handleDeleteAccount}
            className="neo-btn w-full sm:w-auto px-5 py-2.5 bg-[#FF7052] text-[#1E1B2E] text-sm disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer"
          >
            {loading ? "Deleting..." : "Permanently Delete My Account"}
          </button>
          <button
            type="button"
            onClick={() => {
              setToken(null);
              setUser(null);
              setConfirmText("");
              setError(null);
            }}
            className="neo-btn w-full sm:w-auto px-4 py-2.5 bg-white text-[#1E1B2E] text-sm cursor-pointer"
          >
            Cancel
          </button>
        </div>
      </div>
    );
  }

  return (
    <form onSubmit={handleLogin} className="neo-card p-6 space-y-4">
      <h2 className="text-xl font-black text-[#1E1B2E]">Sign In to Delete Your Account</h2>
      <p className="text-sm text-[#524F5D]">
        Verify ownership of your account using your Campus Runner email and password.
      </p>

      <div className="space-y-3">
        <div>
          <label className="block text-xs font-bold uppercase tracking-wider text-[#1E1B2E] mb-1">
            Email Address
          </label>
          <input
            type="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="student@lpu.in"
            className="w-full px-3.5 py-2.5 rounded-xl border-2 border-[#1E1B2E] bg-white text-sm focus:outline-none focus:ring-2 focus:ring-[#4B43EF]"
          />
        </div>

        <div>
          <label className="block text-xs font-bold uppercase tracking-wider text-[#1E1B2E] mb-1">
            Password
          </label>
          <input
            type="password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="••••••••"
            className="w-full px-3.5 py-2.5 rounded-xl border-2 border-[#1E1B2E] bg-white text-sm focus:outline-none focus:ring-2 focus:ring-[#4B43EF]"
          />
        </div>
      </div>

      {error && (
        <p className="text-sm font-bold text-[#DC2626] bg-[#FEE2E2] border-2 border-[#DC2626] rounded-xl px-3 py-2">
          {error}
        </p>
      )}

      <button
        type="submit"
        disabled={loading}
        className="neo-btn w-full sm:w-auto px-5 py-2.5 bg-[#4B43EF] text-white text-sm disabled:opacity-50 cursor-pointer"
      >
        {loading ? "Signing in..." : "Verify & Continue"}
      </button>
    </form>
  );
}
