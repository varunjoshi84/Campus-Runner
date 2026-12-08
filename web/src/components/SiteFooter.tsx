import Link from "next/link";

export function SiteFooter() {
  return (
    <footer className="w-full border-t-[2.5px] border-[#1E1B2E] bg-white mt-12">
      <div className="max-w-4xl mx-auto px-4 sm:px-6 py-6 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 text-sm">
        <div>
          <p className="font-extrabold text-[#1E1B2E]">Campus Runner</p>
          <p className="text-[#524F5D] text-xs mt-0.5">
            Peer-to-peer student delivery at Lovely Professional University.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-4 font-semibold text-xs text-[#1E1B2E]">
          <Link href="/privacy-policy" className="underline underline-offset-4 hover:text-[#4B43EF]">
            Privacy Policy
          </Link>
          <Link href="/delete-account" className="underline underline-offset-4 hover:text-[#4B43EF]">
            Delete Account
          </Link>
          <Link href="/terms" className="underline underline-offset-4 hover:text-[#4B43EF]">
            Terms of Service
          </Link>
          <a
            href="mailto:support@campusrunner.app"
            className="underline underline-offset-4 hover:text-[#4B43EF]"
          >
            Contact Support
          </a>
        </div>
      </div>
    </footer>
  );
}
