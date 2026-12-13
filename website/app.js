/*
 * VANSYC Website Interactive Controller
 * - Studio theme toggle (Swiss Paper / VANSYC Obsidian)
 * - Live interactive phone instrument (Liquid Glass Player / Posterr Live / Vansyc Island)
 * - Posterr Live Motion simulator (Soft Float / Orbit Drift / Vinyl Breeze + Lyric Player)
 * - Real GitHub Releases API check for automatic direct APK download binding
 */

(() => {
  const REPO = "vannn626-afk/vansyc-v2";
  const RELEASES_URL = `https://github.com/${REPO}/releases`;
  const ACTIONS_URL = `https://github.com/${REPO}/actions/workflows/build-vansyc-apk.yml`;

  // -------------------------------------------------------
  // 1. Studio Theme Toggle (Swiss Paper <-> VANSYC Obsidian)
  // -------------------------------------------------------
  const root = document.documentElement;
  const themeBtn = document.getElementById("themeToggle");
  const themeLabel = document.getElementById("themeLabel");

  function applyTheme(theme) {
    if (theme === "obsidian") {
      root.setAttribute("data-theme", "obsidian");
      if (themeLabel) themeLabel.textContent = "OBSIDIAN";
    } else {
      root.removeAttribute("data-theme");
      if (themeLabel) themeLabel.textContent = "PAPER";
    }
    try {
      localStorage.setItem("vansyc_web_theme", theme);
    } catch (_) {}
  }

  let savedTheme = "paper";
  try {
    savedTheme = localStorage.getItem("vansyc_web_theme") || "paper";
  } catch (_) {}
  applyTheme(savedTheme);

  if (themeBtn) {
    themeBtn.addEventListener("click", () => {
      const next = root.getAttribute("data-theme") === "obsidian" ? "paper" : "obsidian";
      applyTheme(next);
    });
  }

  // -------------------------------------------------------
  // 2. Hero Interactive Phone Instrument
  // -------------------------------------------------------
  const phoneFrame = document.getElementById("heroPhoneFrame");
  const stageTabs = document.querySelectorAll("[data-stage-view]");
  const stageViews = document.querySelectorAll("[data-phone-view]");
  const stageCaption = document.getElementById("stageCaption");

  const captions = {
    player: "01 / Optical Liquid Glass Player + Vinyl Spin + Synced Lyrics",
    posterr: "02 / Posterr 3.0 — On-Device 3-Layer Depth + Motion Photo",
    island: "03 / Universal Vansyc Island — Native WindowManager (<2MB RAM)",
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
      playToggleBtn.setAttribute("aria-label", isPlaying ? "Pause demo" : "Play demo");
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
      document.querySelectorAll("[data-motion-preset]").forEach((b) => b.classList.toggle("active", b === btn));
    });
  });

  document.querySelectorAll("[data-clip-sec]").forEach((btn) => {
    btn.addEventListener("click", () => {
      clipDuration = Number(btn.getAttribute("data-clip-sec")) || 8;
      document.querySelectorAll("[data-clip-sec]").forEach((b) => b.classList.toggle("active", b === btn));
      if (labBadge) labBadge.textContent = `LIVE • ${clipDuration}S`;
    });
  });

  const labLyricToggle = document.getElementById("labLyricToggle");
  if (labLyricToggle && labLyricWidget) {
    labLyricToggle.addEventListener("click", () => {
      lyricEnabled = !lyricEnabled;
      labLyricToggle.classList.toggle("active", lyricEnabled);
      labLyricToggle.textContent = lyricEnabled ? "LYRIC PLAYER: ON" : "LYRIC PLAYER: OFF";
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
        ty = Math.sin(angle) * 10;
        rot = Math.sin(angle + 0.5) * 2.1;
        tiltX = Math.sin(angle * 0.5) * 4;
        tiltY = Math.cos(angle) * 6;
      } else if (motionPreset === "orbit") {
        tx = Math.sin(angle) * 10;
        ty = Math.sin(angle * 2) * 8;
        rot = Math.cos(angle) * 3.2;
        tiltX = Math.sin(angle) * 7;
        tiltY = Math.cos(angle) * 10;
      } else {
        tx = Math.sin(angle * 0.5) * 3;
        ty = Math.sin(angle) * 7;
        rot = Math.sin(angle) * 1.4;
        tiltX = Math.cos(angle) * 3;
        tiltY = Math.sin(angle) * 5;
      }
      labCard.style.transform = `perspective(720px) translate3d(${tx.toFixed(2)}px, ${ty.toFixed(2)}px, 0) rotateZ(${rot.toFixed(2)}deg) rotateX(${tiltX.toFixed(2)}deg) rotateY(${tiltY.toFixed(2)}deg)`;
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
  // 4. Live GitHub Release APK Lookup (Real Data, No Mock)
  // -------------------------------------------------------
  const releaseVersionEl = document.getElementById("releaseVersion");
  const releaseMetaEl = document.getElementById("releaseMeta");
  const primaryDownloadLinks = document.querySelectorAll("[data-apk-download]");

  async function hydrateLatestRelease() {
    try {
      const resp = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, {
        headers: { Accept: "application/vnd.github+json" },
      });
      if (!resp.ok) throw new Error("No published release yet");
      const data = await resp.json();
      const apkAsset = Array.isArray(data.assets)
        ? data.assets.find((a) => typeof a.name === "string" && a.name.toLowerCase().endsWith(".apk"))
        : null;

      if (data.tag_name && releaseVersionEl) {
        releaseVersionEl.textContent = data.tag_name;
      }
      if (apkAsset && apkAsset.browser_download_url) {
        const sizeMb = apkAsset.size ? `${(apkAsset.size / (1024 * 1024)).toFixed(1)} MB` : "APK";
        if (releaseMetaEl) {
          releaseMetaEl.textContent = `${apkAsset.name} • ${sizeMb} • Direct GitHub Release`;
        }
        primaryDownloadLinks.forEach((link) => {
          link.setAttribute("href", apkAsset.browser_download_url);
        });
      } else if (data.html_url) {
        primaryDownloadLinks.forEach((link) => link.setAttribute("href", data.html_url));
      }
    } catch (_) {
      // Graceful real fallback to GitHub Releases & Actions APK artifacts
      if (releaseMetaEl) {
        releaseMetaEl.textContent = "v14.0.1 • Android 7.0 – 16+ (API 24–37) • GitHub Releases / Actions";
      }
      primaryDownloadLinks.forEach((link) => {
        if (!link.getAttribute("href") || link.getAttribute("href") === "#download") {
          link.setAttribute("href", RELEASES_URL);
        }
      });
    }
  }
  hydrateLatestRelease();

  const actionsLink = document.getElementById("actionsBuildLink");
  if (actionsLink) actionsLink.setAttribute("href", ACTIONS_URL);

  // -------------------------------------------------------
  // 5. Subtle Swiss Scroll Reveal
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
      { threshold: 0.12 },
    );
    revealEls.forEach((el) => io.observe(el));
  } else {
    revealEls.forEach((el) => el.classList.add("is-visible"));
  }
})();
