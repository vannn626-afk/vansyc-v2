/*
 * VANSYC Minimal Monochrome Website Controller
 * - Light / Dark theme toggle (White <-> Black)
 * - Interactive device preview switcher (Player / Posterr Live / Island)
 * - Automatic GitHub Releases direct APK link resolver
 */

(() => {
  // Ubah RELEASE_REPO jika APK dipublikasikan di repo publik khusus rilis,
  // atau isi DIRECT_APK_URL untuk memakai tautan unduhan langsung tertentu.
  const RELEASE_REPO = "vannn626-afk/vansyc-v2";
  const DIRECT_APK_URL = "";
  const RELEASES_URL = `https://github.com/${RELEASE_REPO}/releases`;

  // -------------------------------------------------------
  // 1. Minimal Light / Dark Switch
  // -------------------------------------------------------
  const root = document.documentElement;
  const themeToggle = document.getElementById("themeToggle");
  const themeLabel = document.getElementById("themeLabel");
  const metaTheme = document.querySelector('meta[name="theme-color"]');

  function applyTheme(mode) {
    const isDark = mode === "dark";
    if (isDark) {
      root.setAttribute("data-theme", "dark");
    } else {
      root.removeAttribute("data-theme");
    }
    if (themeLabel) themeLabel.textContent = isDark ? "Light" : "Dark";
    if (metaTheme) metaTheme.setAttribute("content", isDark ? "#09090B" : "#FFFFFF");
    try {
      localStorage.setItem("vansyc_mono_theme", mode);
    } catch (_) {}
  }

  let initialTheme = "light";
  try {
    initialTheme = localStorage.getItem("vansyc_mono_theme") || "light";
  } catch (_) {}
  applyTheme(initialTheme);

  if (themeToggle) {
    themeToggle.addEventListener("click", () => {
      const next = root.getAttribute("data-theme") === "dark" ? "light" : "dark";
      applyTheme(next);
    });
  }

  // -------------------------------------------------------
  // 2. Device Showcase Switcher
  // -------------------------------------------------------
  const device = document.getElementById("previewDevice");
  const modeTabs = document.querySelectorAll("[data-mode]");
  const screens = document.querySelectorAll("[data-screen]");
  const captionEl = document.getElementById("showcaseCaption");

  const captions = {
    player: "Pemutar Vinyl & Lirik Sinkron",
    posterr: "Posterr 3.0 — Live Motion Photo (.jpg)",
    island: "Universal Vansyc Island (<2 MB RAM)",
  };

  modeTabs.forEach((tab) => {
    tab.addEventListener("click", () => {
      const mode = tab.getAttribute("data-mode");
      modeTabs.forEach((t) => {
        const active = t === tab;
        t.classList.toggle("active", active);
        t.setAttribute("aria-selected", String(active));
      });
      screens.forEach((s) => {
        s.classList.toggle("active", s.getAttribute("data-screen") === mode);
      });
      if (device) {
        device.classList.toggle("is-island", mode === "island");
      }
      if (captionEl && captions[mode]) {
        captionEl.textContent = captions[mode];
      }
    });
  });

  // Minimal Vinyl Play / Pause
  const playToggle = document.getElementById("playToggle");
  const vinylDisc = document.getElementById("vinylDisc");
  const previewLyric = document.getElementById("previewLyric");
  const previewProgress = document.getElementById("previewProgress");

  const lyrics = [
    "Floating quietly through the glass",
    "Every detail crisp and calm",
    "Pure sound with zero noise",
    "Crafted simply for the ears",
  ];
  let playing = true;
  let lineIndex = 0;
  let progress = 38;

  if (playToggle && vinylDisc) {
    playToggle.addEventListener("click", () => {
      playing = !playing;
      vinylDisc.classList.toggle("paused", !playing);
      playToggle.textContent = playing ? "II" : "▶";
    });
  }

  setInterval(() => {
    if (!playing) return;
    progress = progress >= 96 ? 12 : progress + 4;
    if (previewProgress) previewProgress.style.width = `${progress}%`;
    if (progress % 24 === 0) {
      lineIndex = (lineIndex + 1) % lyrics.length;
      if (previewLyric) previewLyric.textContent = lyrics[lineIndex];
    }
  }, 700);

  // -------------------------------------------------------
  // 3. Automatic GitHub Release APK Link Binding
  // -------------------------------------------------------
  const heroVersion = document.getElementById("heroVersion");
  const releaseVersion = document.getElementById("releaseVersion");
  const releaseMeta = document.getElementById("releaseMeta");
  const downloadBtnText = document.getElementById("downloadBtnText");
  const heroDownloadLabel = document.getElementById("heroDownloadLabel");
  const releasesLink = document.getElementById("releasesLink");
  const apkLinks = document.querySelectorAll("[data-apk-download]");

  if (releasesLink) releasesLink.setAttribute("href", RELEASES_URL);

  async function resolveLatestApk() {
    if (DIRECT_APK_URL) {
      apkLinks.forEach((el) => el.setAttribute("href", DIRECT_APK_URL));
      if (downloadBtnText) downloadBtnText.textContent = "Download APK Langsung";
      return;
    }

    try {
      const response = await fetch(`https://api.github.com/repos/${RELEASE_REPO}/releases/latest`, {
        headers: { Accept: "application/vnd.github+json" },
      });
      if (!response.ok) throw new Error("No public release");
      const release = await response.json();
      const apk = Array.isArray(release.assets)
        ? release.assets.find(
            (asset) => typeof asset.name === "string" && asset.name.toLowerCase().endsWith(".apk"),
          )
        : null;

      if (release.tag_name) {
        if (heroVersion) heroVersion.textContent = release.tag_name;
        if (releaseVersion) releaseVersion.textContent = release.tag_name;
      }

      if (apk && apk.browser_download_url) {
        const mb = apk.size ? `${(apk.size / (1024 * 1024)).toFixed(1)} MB` : "APK";
        apkLinks.forEach((el) => el.setAttribute("href", apk.browser_download_url));
        if (releaseMeta) releaseMeta.textContent = `${apk.name} • ${mb} • Android 7.0 – 16+`;
        if (downloadBtnText) downloadBtnText.textContent = `Download APK (${mb})`;
        if (heroDownloadLabel) heroDownloadLabel.textContent = `Download ${release.tag_name || "APK"}`;
      } else if (release.html_url) {
        apkLinks.forEach((el) => el.setAttribute("href", release.html_url));
      }
    } catch (_) {
      apkLinks.forEach((el) => el.setAttribute("href", RELEASES_URL));
    }
  }
  resolveLatestApk();

  // -------------------------------------------------------
  // 4. Subtle Scroll Reveal
  // -------------------------------------------------------
  const revealItems = document.querySelectorAll(".reveal");
  if ("IntersectionObserver" in window) {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.1 },
    );
    revealItems.forEach((item) => observer.observe(item));
  } else {
    revealItems.forEach((item) => item.classList.add("is-visible"));
  }
})();
