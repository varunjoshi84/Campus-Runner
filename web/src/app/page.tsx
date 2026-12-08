import Link from "next/link";

export default function HomePage() {
  return (
    <div className="space-y-8">
      {/* Hero */}
      <section className="neo-card p-5 sm:p-10 bg-white">
        <div className="flex flex-wrap items-center gap-2 mb-4">
          <span className="neo-badge px-3 py-1 text-xs bg-[#86E3CE] text-[#1E1B2E]">
            LPU Campus Delivery
          </span>
          <span className="neo-badge px-3 py-1 text-xs bg-[#FFCC33] text-[#1E1B2E]">
            Android App · Google Play
          </span>
        </div>

        <h1 className="text-2xl sm:text-4xl lg:text-5xl font-black tracking-tight text-[#1E1B2E] leading-[1.12]">
          Already at the canteen?
          <br />
          <span className="text-[#4B43EF]">Deliver on your way.</span>
        </h1>

        <p className="mt-4 text-sm sm:text-base lg:text-lg text-[#524F5D] max-w-2xl leading-relaxed">
          Campus Runner connects university students who need essentials from campus shops with
          fellow students already nearby. Post a <strong>Buy For Me</strong> request or switch on{" "}
          <strong>Runner Mode</strong> to earn rewards between classes.
        </p>

        <div className="mt-6 flex flex-col sm:flex-row flex-wrap gap-3">
          <a
            href="#play-store"
            className="neo-btn w-full sm:w-auto text-center px-5 py-3 bg-[#4B43EF] text-white text-sm inline-flex items-center justify-center gap-2"
          >
            Get it on Google Play (Coming Soon)
          </a>
          <Link
            href="/privacy-policy"
            className="neo-btn w-full sm:w-auto text-center px-5 py-3 bg-[#FFCC33] text-[#1E1B2E] text-sm"
          >
            Privacy Policy
          </Link>
          <Link
            href="/delete-account"
            className="neo-btn w-full sm:w-auto text-center px-5 py-3 bg-white text-[#1E1B2E] text-sm"
          >
            Account &amp; Data Deletion
          </Link>
        </div>
      </section>

      {/* Core App Features (mirrors Android app) */}
      <section className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="neo-card p-5 flex flex-col justify-between">
          <div>
            <span className="neo-badge inline-block px-2.5 py-0.5 text-xs bg-[#86E3CE] mb-3">
              Discover
            </span>
            <h2 className="font-black text-lg text-[#1E1B2E]">30+ Campus Shops</h2>
            <p className="text-sm text-[#524F5D] mt-1.5 leading-relaxed">
              Browse UniMall, canteens, pharmacies, and stationery shops with live OpenStreetMap
              pins and distance sorting.
            </p>
          </div>
        </div>

        <div className="neo-card p-5 flex flex-col justify-between">
          <div>
            <span className="neo-badge inline-block px-2.5 py-0.5 text-xs bg-[#FF7052] mb-3">
              Buy For Me
            </span>
            <h2 className="font-black text-lg text-[#1E1B2E]">Custom Requests</h2>
            <p className="text-sm text-[#524F5D] mt-1.5 leading-relaxed">
              Add items, estimated budget, delivery hostel/block, and runner reward. Track every
              step live from Open to Delivered.
            </p>
          </div>
        </div>

        <div className="neo-card p-5 flex flex-col justify-between">
          <div>
            <span className="neo-badge inline-block px-2.5 py-0.5 text-xs bg-[#C4B5FD] mb-3">
              Runner Mode
            </span>
            <h2 className="font-black text-lg text-[#1E1B2E]">Earn Between Classes</h2>
            <p className="text-sm text-[#524F5D] mt-1.5 leading-relaxed">
              Go online when you&apos;re at a shop, accept nearby requests with one tap, and
              receive UPI or cash rewards upon delivery.
            </p>
          </div>
        </div>
      </section>

      {/* Play Store Compliance Quick Links */}
      <section id="play-store" className="neo-card p-6 bg-[#FFF8E7]">
        <h2 className="font-black text-xl text-[#1E1B2E]">App Support &amp; Store Policies</h2>
        <p className="text-sm text-[#524F5D] mt-1">
          Official documentation and self-service account tools for Campus Runner users and Google
          Play reviewers.
        </p>
        <div className="mt-4 grid grid-cols-1 sm:grid-cols-3 gap-3 text-sm">
          <Link
            href="/privacy-policy"
            className="p-4 rounded-xl bg-white border-2 border-[#1E1B2E] hover:bg-[#FFCC33]/20 transition-colors"
          >
            <p className="font-extrabold text-[#1E1B2E]">Privacy Policy →</p>
            <p className="text-xs text-[#524F5D] mt-1">
              How we handle location, profile, and order data.
            </p>
          </Link>
          <Link
            href="/delete-account"
            className="p-4 rounded-xl bg-white border-2 border-[#1E1B2E] hover:bg-[#FF7052]/20 transition-colors"
          >
            <p className="font-extrabold text-[#1E1B2E]">Delete Account →</p>
            <p className="text-xs text-[#524F5D] mt-1">
              Permanently delete your account and associated data.
            </p>
          </Link>
          <Link
            href="/terms"
            className="p-4 rounded-xl bg-white border-2 border-[#1E1B2E] hover:bg-[#86E3CE]/25 transition-colors"
          >
            <p className="font-extrabold text-[#1E1B2E]">Terms of Service →</p>
            <p className="text-xs text-[#524F5D] mt-1">
              Community rules for requesters and campus runners.
            </p>
          </Link>
        </div>
      </section>
    </div>
  );
}
