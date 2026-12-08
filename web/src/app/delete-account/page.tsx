import type { Metadata } from "next";
import { DeleteAccountClient } from "@/components/DeleteAccountClient";

export const metadata: Metadata = {
  title: "Delete Account & Data — Campus Runner",
  description: "Permanently delete your Campus Runner account and associated personal data.",
};

export default function DeleteAccountPage() {
  return (
    <div className="space-y-6">
      <section className="neo-card p-6 sm:p-8 space-y-3">
        <span className="neo-badge inline-block px-3 py-1 text-xs bg-[#FF7052]">
          Google Play Data Safety
        </span>
        <h1 className="text-3xl font-black text-[#1E1B2E]">Account &amp; Data Deletion</h1>
        <p className="text-sm sm:text-base text-[#524F5D] leading-relaxed">
          You can permanently delete your Campus Runner account and personal data below. This
          action is immediate and cannot be undone.
        </p>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2 text-sm">
          <div className="p-4 rounded-xl bg-[#FFF8E7] border-2 border-[#1E1B2E]">
            <p className="font-extrabold text-[#1E1B2E] mb-1.5">Data Permanently Deleted</p>
            <ul className="list-disc pl-4 space-y-1 text-xs text-[#524F5D]">
              <li>Account profile (name, email, phone, Google ID)</li>
              <li>Active and historical Runner Mode sessions &amp; coordinates</li>
              <li>Buy For Me requests created by your account</li>
              <li>Notification history and request rejection logs</li>
            </ul>
          </div>

          <div className="p-4 rounded-xl bg-[#FFF8E7] border-2 border-[#1E1B2E]">
            <p className="font-extrabold text-[#1E1B2E] mb-1.5">Google Sign-In Accounts</p>
            <p className="text-xs text-[#524F5D] leading-relaxed">
              If you registered exclusively via <strong>Continue with Google</strong> and have no
              password, email{" "}
              <a
                href="mailto:support@campusrunner.app?subject=Account%20Deletion%20Request"
                className="font-bold text-[#4B43EF] underline"
              >
                support@campusrunner.app
              </a>{" "}
              from your registered Google email address with the subject{" "}
              <em>&ldquo;Account Deletion Request&rdquo;</em> and we will delete your data within
              48 hours.
            </p>
          </div>
        </div>
      </section>

      <DeleteAccountClient />
    </div>
  );
}
