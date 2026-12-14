/*
 * VANSYC Optical Liquid Glass Website Controller
 * - Theme toggle (Frost White <-> Obsidian Glass)
 * - Interactive Glass Phone Preview (Player / Posterr Live / Vansyc Island)
 * - Live Posterr Motion Studio simulator (Soft Float / Orbit Drift / Vinyl Breeze)
 * - Automatic GitHub Releases APK resolver (with optional direct APK override)
 */

(() => {
  // Ubah RELEASE_REPO jika kamu menaruh APK di repo publik khusus rilis
  // (contoh: "vannn626-afk/vansyc-releases"), atau isi DIRECT_APK_URL jika memakai link langsung.
  const RELEASE_REPO = "vannn626-afk/vansyc-v2";
  const DIRECT_APK_URL = "";
  const RELEASES_URL = `https://github.com/${RELEASE_REPO}/releases`;

  // -------------------------------------------------------
  // 1. Theme Switch (Frost White <-> Obsidian Glass)
  // -------------------------------------------------------
  const root = document.documentElement;
  const themeBtn = document.getElementById("themeToggle");
  const themeLabel = document.getElementById("themeLabel");
  const themeColorMeta = document.querySelector('meta[name="theme-color"]');

  function applyTheme(theme) {
    if (theme === "obsidian") {
      root.setAttribute("data-theme", "obsidian");
      if (themeLabel) themeLabel.textContent = "Gelap";
      if (themeColorMeta) themeColorMeta.setAttribute("content", "#060911");
    } else {
      root.removeAttribute("data-theme");
      if (themeLabel) themeLabel.textContent = "Terang";
      if (themeColorMeta) themeColorMeta.setAttribute("content", "#F4F7FC");
    }
    try {
      localStorage.setItem("vansyc_glass_theme", theme);
    } catch (_) {}
  }

  let savedTheme = "light";
  try {
    savedTheme = localStorage.getItem("vansyc_glass_theme") || "light";
  } catch (_) {}
  applyTheme(savedTheme);

  if (themeBtn) {
    themeBtn.addEventListener("click", () => {
      const next = root.getAttribute("data-theme") === "obsidian" ? "light" : "obsidian";
      applyTheme(next);
    });
  }

  // -------------------------------------------------------
  // 2. Hero Interactive Phone Preview
  // -------------------------------------------------------
  const phoneFrame = document.getElementById("heroPhoneFrame");
  const stageTabs = document.querySelectorAll("[data-stage-view]");
  const stageViews = document.querySelectorAll("[data-phone-view]");
  const stageCaption = document.getElementById("stageCaption");

  const captions = {
    player: "Optical Liquid Glass Player dengan Vinyl Spin & Lirik Sinkron",
    posterr: "Posterr 3.0 — Segmentasi 3 Lapis & Ekspor Motion Photo (.jpg)",
    island: "Universal Vansyc Island — WindowManager Overlay (<2 MB RAM)",
  };

  function setStageView(viewKey) {
    stageTabs.forEach((btn) => {
      const active = btn.getAttribute("data-stage-view") === viewKey;
      btn.classList.toggle("active", active);
      btn.setAttribute("aria-selected", String(active));
    });
    stageViews.forEach((panel) => {
      panel.classList.toggle("active", panel.getAttribute("data-phone-view") === viewKey);
    });
    if (phoneFrame) {
      phoneFrame.classList.toggle("mode-island", viewKey === "island");
    }
    if (stageCaption && captions[viewKey]) {
      stageCaption.textContent = captions[viewKey];
    }
  }

  stageTabs.forEach((btn) => {
    btn.addEventListener("click", () => setStageView(btn.getAttribute("data-stage-view")));
  });

  // Mini interactive player inside Hero Phone
  const playToggleBtn = document.getElementById("heroPlayToggle");
  const vinylDisc = document.getElementById("heroVinylDisc");
  const lyricLineEl = document.getElementById("heroLyricLine");
  const progressFillEl = document.getElementById("heroProgressFill");

  const demoLyrics = [
    "Floating through the midnight glass",
    "Every bassline crisp and slow",
    "Liquid light across the room",
    "Pure sound, zero noise below",
  ];
  let isPlaying = true;
  let lyricIdx = 0;
  let progressPct = 42;

  if (playToggleBtn && vinylDisc) {
    playToggleBtn.addEventListener("click", () => {
      isPlaying = !isPlaying;
      vinylDisc.classList.toggle("paused", !isPlaying);
      playToggleBtn.textContent = isPlaying ? "II" : "▶";
      playToggleBtn.setAttribute("aria-label", isPlaying ? "Jeda pratinjau" : "Putar pratinjau");
    });
  }

  setInterval(() => {
    if (!isPlaying) return;
    progressPct = progressPct >= 96 ? 12 : progressPct + 4;
    if (progressFillEl) progressFillEl.style.width = `${progressPct}%`;
    if (progressPct % 24 === 0) {
      lyricIdx = (lyricIdx + 1) % demoLyrics.length;
      if (lyricLineEl) lyricLineEl.textContent = demoLyrics[lyricIdx];
    }
  }, 650);

  // -------------------------------------------------------
  // 3. Interactive Posterr Live Motion Lab
  // -------------------------------------------------------
  const labCard = document.getElementById("labFloatingCard");
  const labLyricWidget = document.getElementById("labLyricWidget");
  const labLyricPrev = document.getElementById("labLyricPrev");
  const labLyricActive = document.getElementById("labLyricActive");
  const labLyricNext = document.getElementById("labLyricNext");
  const labProgress = document.getElementById("labProgress");
  const labBadge = document.getElementById("labLiveBadge");

  let motionPreset = "float";
  let clipDuration = 8;
  let lyricEnabled = true;

  const labLines = [
    "Drifting through the midnight glow",
    "Every note floats slow and low",
    "Liquid glass in stereo",
    "Depth behind the silhouette",
  ];

  document.querySelectorAll("[data-motion-preset]").forEach((btn) => {
    btn.addEventListener("click", () => {
      motionPreset = btn.getAttribute("data-motion-preset");
      document
        .querySelectorAll("[data-motion-preset]")
        .forEach((b) => b.classList.toggle("active", b === btn));
    });
  });

  document.querySelectorAll("[data-clip-sec]").forEach((btn) => {
    btn.addEventListener("click", () => {
      clipDuration = Number(btn.getAttribute("data-clip-sec")) || 8;
      document
        .querySelectorAll("[data-clip-sec]")
        .forEach((b) => b.classList.toggle("active", b === btn));
      if (labBadge) labBadge.textContent = `LIVE • ${clipDuration}S`;
    });
  });

  const labLyricToggle = document.getElementById("labLyricToggle");
  if (labLyricToggle && labLyricWidget) {
    labLyricToggle.addEventListener("click", () => {
      lyricEnabled = !lyricEnabled;
      labLyricToggle.classList.toggle("active", lyricEnabled);
      labLyricToggle.textContent = lyricEnabled ? "Lyric Player: Aktif" : "Lyric Player: Nonaktif";
      labLyricWidget.classList.toggle("hidden", !lyricEnabled);
    });
  }

  const startTs = performance.now();
  function animateLab(now) {
    const t = ((now - startTs) / 1000) % clipDuration;
    const progress = t / clipDuration;
    const omega = (Math.PI * 2) / clipDuration;
    const angle = t * omega;

    if (labCard) {
      let tx = 0;
      let ty = 0;
      let rot = 0;
      let tiltX = 0;
      let tiltY = 0;
      if (motionPreset === "float") {
        tx = Math.cos(angle * 0.5) * 4;
        ty = Math.sin(angle) * 9;
        rot = Math.sin(angle + 0.5) * 2;
        tiltX = Math.sin(angle * 0.5) * 3.5;
        tiltY = Math.cos(angle) * 5.5;
      } else if (motionPreset === "orbit") {
        tx = Math.sin(angle) * 9;
        ty = Math.sin(angle * 2) * 7.5;
        rot = Math.cos(angle) * 3;
        tiltX = Math.sin(angle) * 6.5;
        tiltY = Math.cos(angle) * 9;
      } else {
        tx = Math.sin(angle * 0.5) * 3;
        ty = Math.sin(angle) * 6.5;
        rot = Math.sin(angle) * 1.4;
        tiltX = Math.cos(angle) * 2.5;
        tiltY = Math.sin(angle) * 4.5;
      }
      labCard.style.transform = `perspective(760px) translate3d(${tx.toFixed(2)}px, ${ty.toFixed(2)}px, 0) rotateZ(${rot.toFixed(2)}deg) rotateX(${tiltX.toFixed(2)}deg) rotateY(${tiltY.toFixed(2)}deg)`;
    }

    if (labProgress) {
      labProgress.style.width = `${Math.max(6, progress * 100).toFixed(1)}%`;
    }

    const activeIdx = Math.min(labLines.length - 1, Math.floor(progress * labLines.length));
    if (labLyricPrev) labLyricPrev.textContent = labLines[activeIdx - 1] || " ";
    if (labLyricActive) labLyricActive.textContent = labLines[activeIdx];
    if (labLyricNext) labLyricNext.textContent = labLines[activeIdx + 1] || " ";

    requestAnimationFrame(animateLab);
  }
  requestAnimationFrame(animateLab);

  // -------------------------------------------------------
  // 4. Live GitHub Release APK Binding
  // -------------------------------------------------------
  const releaseVersionEl = document.getElementById("releaseVersion");
  const heroVersionTagEl = document.getElementById("heroVersionTag");
  const releaseMetaEl = document.getElementById("releaseMeta");
  const downloadBtnLabel = document.getElementById("downloadBtnLabel");
  const primaryDownloadLinks = document.querySelectorAll("[data-apk-download]");
  const actionsLink = document.getElementById("actionsBuildLink");

  if (actionsLink) {
    actionsLink.setAttribute("href", RELEASES_URL);
  }

  async function hydrateLatestRelease() {
    if (DIRECT_APK_URL) {
      primaryDownloadLinks.forEach((link) => link.setAttribute("href", DIRECT_APK_URL));
      if (downloadBtnLabel) downloadBtnLabel.textContent = "Download VANSYC APK Langsung";
      return;
    }

    try {
      const resp = await fetch(`https://api.github.com/repos/${RELEASE_REPO}/releases/latest`, {
        headers: { Accept: "application/vnd.github+json" },
      });
      if (!resp.ok) throw new Error("No public release available yet");
      const data = await resp.json();
      const apkAsset = Array.isArray(data.assets)
        ? data.assets.find(
            (a) => typeof a.name === "string" && a.name.toLowerCase().endsWith(".apk"),
          )
        : null;

      if (data.tag_name) {
        if (releaseVersionEl) releaseVersionEl.textContent = data.tag_name;
        if (heroVersionTagEl) heroVersionTagEl.textContent = data.tag_name;
      }

      if (apkAsset && apkAsset.browser_download_url) {
        const sizeMb = apkAsset.size ? `${(apkAsset.size / (1024 * 1024)).toFixed(1)} MB` : "APK";
        if (releaseMetaEl) {
          releaseMetaEl.textContent = `${apkAsset.name} • ${sizeMb} • Unduhan Langsung`;
        }
        if (downloadBtnLabel) {
          downloadBtnLabel.textContent = `Download ${apkAsset.name} (${sizeMb})`;
        }
        primaryDownloadLinks.forEach((link) => {
          link.setAttribute("href", apkAsset.browser_download_url);
        });
      } else if (data.html_url) {
        primaryDownloadLinks.forEach((link) => link.setAttribute("href", data.html_url));
      }
    } catch (_) {
      if (releaseMetaEl) {
        releaseMetaEl.textContent = "v14.0.1 • Android 7.0 – 16+ • Gratis & Open Source";
      }
      primaryDownloadLinks.forEach((link) => {
        if (!link.getAttribute("href") || link.getAttribute("href") === "#download") {
          link.setAttribute("href", RELEASES_URL);
        }
      });
    }
  }
  hydrateLatestRelease();

  // -------------------------------------------------------
  // 5. Calm Scroll Reveal
  // -------------------------------------------------------
  const revealEls = document.querySelectorAll(".reveal");
  if ("IntersectionObserver" in window) {
    const io = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            io.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.1 },
    );
    revealEls.forEach((el) => io.observe(el));
  } else {
    revealEls.forEach((el) => el.classList.add("is-visible"));
  }
})();
