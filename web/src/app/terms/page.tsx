import type { Metadata } from "next";

export const metadata: Metadata = {
  title: "Terms of Service — Campus Runner",
  description: "Terms of Service for Campus Runner.",
};

export default function TermsPage() {
  return (
    <article className="neo-card p-6 sm:p-10 space-y-6 text-sm sm:text-base leading-relaxed">
      <div>
        <span className="neo-badge inline-block px-3 py-1 text-xs bg-[#C4B5FD] mb-3">
          Last Updated: December 8, 2026
        </span>
        <h1 className="text-3xl font-black text-[#1E1B2E]">Terms of Service</h1>
        <p className="text-[#524F5D] mt-2">
          By creating an account or using Campus Runner, you agree to these Terms of Service.
        </p>
      </div>

      <section className="space-y-2">
        <h2 className="text-xl font-black text-[#1E1B2E]">1. Peer-to-Peer Platform</h2>
        <p className="text-[#524F5D]">
          Campus Runner is a student-to-student coordination platform. Requesters and Runners act
          independently. Runners agree to purchase only lawful campus items and deliver them
          promptly; Requesters agree to reimburse actual item costs plus the agreed runner reward
          upon delivery.
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-xl font-black text-[#1E1B2E]">2. Prohibited Items &amp; Conduct</h2>
        <p className="text-[#524F5D]">
          You may not use Campus Runner to request or transport illegal, restricted, or hazardous
          goods, or to harass other students. Violations may result in immediate account
          termination.
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-xl font-black text-[#1E1B2E]">3. Account Termination</h2>
        <p className="text-[#524F5D]">
          You may stop using the app and delete your account at any time via the{" "}
          <a href="/delete-account" className="font-bold text-[#4B43EF] underline">
            Account Deletion
          </a>{" "}
          page.
        </p>
      </section>
    </article>
  );
}
