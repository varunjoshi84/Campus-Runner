import Link from "next/link";
import type { Metadata } from "next";

export const metadata: Metadata = {
  title: "Privacy Policy — Campus Runner",
  description: "Privacy Policy for the Campus Runner Android application.",
};

export default function PrivacyPolicyPage() {
  return (
    <article className="neo-card p-6 sm:p-10 space-y-6 text-sm sm:text-base leading-relaxed">
      <div>
        <span className="neo-badge inline-block px-3 py-1 text-xs bg-[#FFCC33] mb-3">
          Last Updated: December 8, 2026
        </span>
        <h1 className="text-3xl font-black text-[#1E1B2E]">Privacy Policy</h1>
        <p className="text-[#524F5D] mt-2">
          Campus Runner (&ldquo;we&rdquo;, &ldquo;our&rdquo;, or &ldquo;the App&rdquo;) provides a
          peer-to-peer campus delivery platform for university students. This Privacy Policy explains
          what information we collect, how we use it, and how you can delete your data.
        </p>
      </div>

      <section className="space-y-2">
        <h2 className="text-xl font-black text-[#1E1B2E]">1. Information We Collect</h2>
        <ul className="list-disc pl-5 space-y-1.5 text-[#1E1B2E]">
          <li>
            <strong>Account &amp; Profile Information:</strong> Your name, email address, optional
            phone number, and Google account identifier (if you sign in with Google).
          </li>
          <li>
            <strong>Location Data:</strong>
            <ul className="list-circle pl-5 mt-1 space-y-1 text-[#524F5D]">
              <li>
                <em>Foreground Location:</em> Used on the Home screen to sort nearby campus shops
                and runners by distance.
              </li>
              <li>
                <em>Background / Foreground-Service Location (Runner Mode Only):</em> When you
                explicitly turn <strong>Runner Mode ON</strong>, a visible Android foreground
                service shares your live location with nearby customers until you go offline. We
                never track your location when Runner Mode is OFF.
              </li>
            </ul>
          </li>
          <li>
            <strong>Orders &amp; Requests:</strong> Item descriptions, quantities, estimated/actual
            costs, runner reward tips, delivery location/instructions, and payment method status
            (UPI reference or Cash).
          </li>
          <li>
            <strong>Notifications:</strong> In-app notification history related to your requests and
            deliveries.
          </li>
        </ul>
      </section>

      <section className="space-y-2">
        <h2 className="text-xl font-black text-[#1E1B2E]">2. How We Use Your Information</h2>
        <ul className="list-disc pl-5 space-y-1.5 text-[#524F5D]">
          <li>Authenticate your account and maintain your session securely using JWT tokens.</li>
          <li>Match customer &ldquo;Buy For Me&rdquo; requests with nearby available runners.</li>
          <li>Display real-time order status updates and notifications via Socket.IO.</li>
          <li>
            Enable direct coordination between a customer and their assigned runner during an active
            delivery.
          </li>
        </ul>
      </section>

      <section className="space-y-2">
        <h2 className="text-xl font-black text-[#1E1B2E]">3. Third-Party Services</h2>
        <p className="text-[#524F5D]">
          We do not sell your personal data. We rely on the following infrastructure providers to
          operate the service:
        </p>
        <ul className="list-disc pl-5 space-y-1.5 text-[#524F5D]">
          <li>
            <strong>Google Sign-In:</strong> For optional OAuth authentication.
          </li>
          <li>
            <strong>Supabase (PostgreSQL &amp; PostGIS):</strong> For encrypted database storage and
            spatial distance queries.
          </li>
          <li>
            <strong>Render:</strong> For hosting our backend API and real-time Socket.IO server over
            HTTPS.
          </li>
          <li>
            <strong>OpenStreetMap / OpenFreeMap:</strong> For rendering campus map tiles without
            advertising trackers.
          </li>
        </ul>
      </section>

      <section className="space-y-2">
        <h2 className="text-xl font-black text-[#1E1B2E]">4. Data Retention &amp; Account Deletion</h2>
        <p className="text-[#524F5D]">
          We retain your account and order history while your account is active. You can permanently
          delete your account and all associated personal data at any time using our self-service
          deletion page:
        </p>
        <div className="pt-2">
          <Link
            href="/delete-account"
            className="neo-btn inline-block px-4 py-2.5 bg-[#FF7052] text-[#1E1B2E] text-sm"
          >
            Go to Account Deletion →
          </Link>
        </div>
      </section>

      <section className="space-y-2">
        <h2 className="text-xl font-black text-[#1E1B2E]">5. Children&apos;s Privacy</h2>
        <p className="text-[#524F5D]">
          Campus Runner is intended for university students aged 18 and older. We do not knowingly
          collect personal data from children under 13.
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-xl font-black text-[#1E1B2E]">6. Contact Us</h2>
        <p className="text-[#524F5D]">
          If you have questions about this Privacy Policy or your data, contact us at{" "}
          <a href="mailto:support@campusrunner.app" className="font-bold text-[#4B43EF] underline">
            support@campusrunner.app
          </a>
          .
        </p>
      </section>
    </article>
  );
}
