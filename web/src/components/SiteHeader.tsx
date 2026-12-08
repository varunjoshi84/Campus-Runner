import Link from "next/link";

export function SiteHeader() {
  return (
    <header className="w-full border-b-[2.5px] border-[#1E1B2E] bg-[#FFF8E7]/95 backdrop-blur sticky top-0 z-30">
      <div className="max-w-4xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
        <Link href="/" className="flex items-center gap-2.5 group">
          <span className="w-9 h-9 rounded-xl bg-[#FFCC33] border-2 border-[#1E1B2E] shadow-[2px_2px_0px_#1E1B2E] flex items-center justify-center font-black text-base text-[#1E1B2E]">
            CR
          </span>
          <span className="font-black text-lg tracking-tight text-[#1E1B2E]">
            Campus Runner
          </span>
        </Link>

        <nav className="flex items-center gap-2 sm:gap-3 text-xs sm:text-sm font-bold">
          <Link
            href="/privacy-policy"
            className="px-3 py-1.5 rounded-lg hover:bg-[#FFCC33]/40 transition-colors"
          >
            Privacy
          </Link>
          <Link
            href="/terms"
            className="px-3 py-1.5 rounded-lg hover:bg-[#FFCC33]/40 transition-colors"
          >
            Terms
          </Link>
          <Link
            href="/delete-account"
            className="px-3 py-1.5 rounded-lg bg-[#FF7052] text-[#1E1B2E] border-2 border-[#1E1B2E] shadow-[2px_2px_0px_#1E1B2E] hover:translate-y-[-1px] transition-transform"
          >
            Delete Account
          </Link>
        </nav>
      </div>
    </header>
  );
}
