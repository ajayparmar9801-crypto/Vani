(() => {
  const STRINGS = {
    "gu-IN": {
      heroTitle: "વાણી — તમારો સ્માર્ટ પરિવાર અને અભ્યાસ સાથી",
      heroSubtitle: "વડીલ સંભાળ મોડ અને વિદ્યાર્થી મોડ સાથે ગુજરાતી, હિન્દી અને અંગ્રેજીમાં અવાજ નિયંત્રણ, પરિવારને કૉલ, WhatsApp, દવાનું એલાર્મ અને SOS.",
      modeElder: "👴 વડીલ મોડ",
      modeStudent: "🎓 વિદ્યાર્થી મોડ",
      statusReady: "તૈયાર • બોલવા માટે માઈક અથવા ઓર્બ દબાવો",
      statusListening: "સાંભળી રહી છું... બોલો",
      statusThinking: "વિચારી રહી છું...",
      statusSpeaking: "વાણી બોલી રહી છે...",
      userLabel: "તમે કહ્યું…",
      replyLabel: "વાણીનો જવાબ",
      placeholder: "ગુજરાતીમાં કમાન્ડ લખો (દા.ત. રાજેશ ને ફોન કર, દીકરાને WhatsApp કર)...",
      sendBtn: "મોકલો",
      defaultUser: "હેલો વાણી, આજે કેમ છો?",
      defaultReplyElder: "નમસ્તે! હું વાણી છું. તમે મને પરિવારને કૉલ કરવા, દવાનું રિમાઇન્ડર મૂકવા અથવા WhatsApp મોકલવા કહી શકો છો.",
      defaultReplyStudent: "હેલો! સ્ટુડન્ટ મોડ તૈયાર છે. તમે વિષય સમજવા, નોટ્સનો સારાંશ લેવા અથવા 60 મિનિટ ફોકસ મોડ શરૂ કરી શકો છો.",
      quickElder: [
        { action: "call_first", target: "", label: "📞 પરિવારને કૉલ" },
        { action: "whatsapp_first", target: "", label: "💬 WhatsApp સંદેશ" },
        { action: "scroll_medicine", target: "", label: "💊 દવાનું રિમાઇન્ડર" },
        { action: "emergency_sos", target: "SOS", label: "🚨 ઇમરજન્સી SOS" }
      ],
      quickStudent: [
        { action: "focus_mode", target: "60", label: "⏱️ 1 કલાક ફોકસ મોડ" },
        { action: "chat", target: "Photosynthesis", label: "📚 વિષય સમજાવો" },
        { action: "chat", target: "Summary", label: "📝 પાઠનો સારાંશ" },
        { action: "battery", target: "", label: "🔋 બેટરી તપાસો" }
      ]
    },
    "hi-IN": {
      heroTitle: "वाणी — आपका स्मार्ट परिवार और पढ़ाई साथी",
      heroSubtitle: "बुज़ुर्ग देखभाल मोड और छात्र मोड के साथ हिंदी, गुजराती और अंग्रेज़ी में वॉइस कंट्रोल, कॉल, WhatsApp, दवा अलार्म और SOS।",
      modeElder: "👴 बुज़ुर्ग मोड",
      modeStudent: "🎓 छात्र मोड",
      statusReady: "तैयार • बोलने के लिए माइक या ऑर्ब दबाएँ",
      statusListening: "सुन रही हूँ... बोलें",
      statusThinking: "सोच रही हूँ...",
      statusSpeaking: "वाणी बोल रही है...",
      userLabel: "आपने कहा…",
      replyLabel: "वाणी का उत्तर",
      placeholder: "हिंदी में कमांड लिखें (जैसे राजेश को फोन कर, बैटरी बताएं)...",
      sendBtn: "भेजें",
      defaultUser: "नमस्ते वाणी, क्या हाल है?",
      defaultReplyElder: "नमस्ते! मैं वाणी हूँ। आप मुझसे परिवार को कॉल करने, दवा का रिमाइंडर लगाने या SOS भेजने के लिए कह सकते हैं।",
      defaultReplyStudent: "नमस्ते! छात्र मोड तैयार है। आप कोई विषय समझ सकते हैं या 60 मिनट का फोकस मोड शुरू कर सकते हैं।",
      quickElder: [
        { action: "call_first", target: "", label: "📞 परिवार को कॉल" },
        { action: "whatsapp_first", target: "", label: "💬 WhatsApp संदेश" },
        { action: "scroll_medicine", target: "", label: "💊 दवा रिमाइंडर" },
        { action: "emergency_sos", target: "SOS", label: "🚨 इमरजेंसी SOS" }
      ],
      quickStudent: [
        { action: "focus_mode", target: "60", label: "⏱️ 1 घंटा फोकस मोड" },
        { action: "chat", target: "Photosynthesis", label: "📚 विषय समझाएँ" },
        { action: "chat", target: "Summary", label: "📝 पाठ का सारांश" },
        { action: "battery", target: "", label: "🔋 बैटरी जाँचें" }
      ]
    },
    "en-IN": {
      heroTitle: "Vani — Your Smart Family & Study Voice Companion",
      heroSubtitle: "Elder Care Mode and Student Mode with multilingual voice control, family calls, WhatsApp shortcuts, medicine audio alarms, and Focus Mode.",
      modeElder: "👴 Elder Mode",
      modeStudent: "🎓 Student Mode",
      statusReady: "READY • Tap mic or orb to speak",
      statusListening: "Listening… speak now",
      statusThinking: "Thinking…",
      statusSpeaking: "Vani is speaking…",
      userLabel: "You said…",
      replyLabel: "Vani Reply",
      placeholder: "Type a command (e.g., Call Rajesh, WhatsApp doctor, 15 min medicine)...",
      sendBtn: "Send",
      defaultUser: "Hello Vani, what can you do?",
      defaultReplyElder: "Hello! Elder Mode is active with calm 0.85x speech, large text, family calls, medicine audio alarms, and instant SOS.",
      defaultReplyStudent: "Hi! Student Mode is active. Ask me to explain study topics or start a 60-minute Pomodoro Focus session.",
      quickElder: [
        { action: "call_first", target: "", label: "📞 Call Family" },
        { action: "whatsapp_first", target: "", label: "💬 WhatsApp Family" },
        { action: "scroll_medicine", target: "", label: "💊 Medicine Alarm" },
        { action: "emergency_sos", target: "SOS", label: "🚨 Emergency SOS" }
      ],
      quickStudent: [
        { action: "focus_mode", target: "60", label: "⏱️ 1h Focus Mode" },
        { action: "chat", target: "Photosynthesis", label: "📚 Explain Topic" },
        { action: "chat", target: "Summary", label: "📝 Summarize Notes" },
        { action: "battery", target: "", label: "🔋 Check Battery" }
      ]
    }
  };

  const CONTACTS_KEY = "vani_family_contacts";
  const REMINDERS_KEY = "vani_medicine_reminders";

  const state = {
    lang: "gu-IN",
    mode: "elder",
    batteryPercent: "100%",
    isListening: false,
    isSpeaking: false,
    focusSeconds: 0,
    focusPaused: false,
    focusInterval: null,
    selectedDelayMin: 1,
    contacts: [],
    reminders: [],
    activeReminderId: null,
    deferredInstallPrompt: null
  };

  let recognition = null;

  const els = {
    bridgeBadge: document.getElementById("bridge-badge"),
    batteryLabel: document.getElementById("battery-label"),
    clockLabel: document.getElementById("clock-label"),
    langSelect: document.getElementById("lang-select"),
    elderBtn: document.getElementById("mode-elder-btn"),
    studentBtn: document.getElementById("mode-student-btn"),
    orbShell: document.getElementById("orb-shell"),
    statusPillBtn: document.getElementById("status-pill-btn"),
    statusDot: document.getElementById("status-dot"),
    statusText: document.getElementById("status-text"),
    heroTitle: document.getElementById("hero-title"),
    heroSubtitle: document.getElementById("hero-subtitle"),
    userLabel: document.getElementById("user-card-label"),
    userText: document.getElementById("user-card-text"),
    replyLabel: document.getElementById("reply-card-label"),
    replyText: document.getElementById("reply-card-text"),
    jsonPreview: document.getElementById("json-preview"),
    quickPills: document.getElementById("quick-pills"),
    commandInput: document.getElementById("command-input"),
    sendBtn: document.getElementById("send-command-btn"),
    micBtn: document.getElementById("mic-btn"),
    actionBanner: document.getElementById("action-banner"),
    actionBannerTitle: document.getElementById("action-banner-title"),
    actionBannerDesc: document.getElementById("action-banner-desc"),
    actionBannerLink: document.getElementById("action-banner-link"),
    actionBannerClose: document.getElementById("action-banner-close"),
    medicineAlarmBanner: document.getElementById("medicine-alarm-banner"),
    medicineAlarmTitle: document.getElementById("medicine-alarm-title"),
    medicineAlarmDesc: document.getElementById("medicine-alarm-desc"),
    medicineTakenBtn: document.getElementById("medicine-taken-btn"),
    sosBanner: document.getElementById("sos-banner"),
    sosBannerDesc: document.getElementById("sos-banner-desc"),
    sosCallLink: document.getElementById("sos-call-link"),
    sosWaLink: document.getElementById("sos-wa-link"),
    sosDismissBtn: document.getElementById("sos-dismiss-btn"),
    focusBanner: document.getElementById("focus-banner"),
    focusTimerText: document.getElementById("focus-timer-text"),
    focusPauseBtn: document.getElementById("focus-pause-btn"),
    focusStopBtn: document.getElementById("focus-stop-btn"),
    familyContactForm: document.getElementById("family-contact-form"),
    familyContactsList: document.getElementById("family-contacts-list"),
    instantSosBtn: document.getElementById("instant-sos-btn"),
    medicineForm: document.getElementById("medicine-form"),
    medicineList: document.getElementById("medicine-list"),
    testAlarmBtn: document.getElementById("test-alarm-btn"),
    cookieBanner: document.getElementById("cookie-banner"),
    cookieAccept: document.getElementById("cookie-accept-btn"),
    cookieEssential: document.getElementById("cookie-essential-btn"),
    cookieReopen: document.getElementById("reopen-cookie-btn"),
    contactForm: document.getElementById("contact-form"),
    apkModal: document.getElementById("apk-modal"),
    openApkBtn: document.getElementById("open-apk-modal-btn"),
    closeApkBtn: document.getElementById("close-apk-modal-btn"),
    pwaInstallBtn: document.getElementById("pwa-install-btn")
  };

  function safeJsonParse(raw, fallback) {
    try {
      return raw ? JSON.parse(raw) : fallback;
    } catch {
      return fallback;
    }
  }

  function loadStoredState() {
    const savedContacts = safeJsonParse(localStorage.getItem(CONTACTS_KEY), null);
    if (Array.isArray(savedContacts)) {
      state.contacts = savedContacts;
    } else {
      state.contacts = [];
    }
    const savedReminders = safeJsonParse(localStorage.getItem(REMINDERS_KEY), []);
    state.reminders = Array.isArray(savedReminders) ? savedReminders : [];
  }

  function saveContacts() {
    localStorage.setItem(CONTACTS_KEY, JSON.stringify(state.contacts));
  }

  function saveReminders() {
    localStorage.setItem(REMINDERS_KEY, JSON.stringify(state.reminders));
  }

  function formatWaNumber(tenDigits) {
    const clean = String(tenDigits || "").replace(/\D/g, "");
    if (clean.length === 10) return `91${clean}`;
    return clean;
  }

  function formatTelNumber(tenDigits) {
    const clean = String(tenDigits || "").replace(/\D/g, "");
    if (clean.length === 10) return `+91${clean}`;
    return clean;
  }

  function playAlarmChime(urgent = false) {
    try {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtx) return;
      const ctx = new AudioCtx();
      const notes = urgent ? [880, 660, 880, 660] : [523.25, 659.25, 783.99];
      notes.forEach((freq, idx) => {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = urgent ? "triangle" : "sine";
        osc.frequency.value = freq;
        const start = ctx.currentTime + idx * 0.18;
        gain.gain.setValueAtTime(0.001, start);
        gain.gain.exponentialRampToValueAtTime(0.22, start + 0.03);
        gain.gain.exponentialRampToValueAtTime(0.001, start + 0.16);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start(start);
        osc.stop(start + 0.17);
      });
    } catch {
      // AudioContext may require user interaction in strict browsers
    }
  }

  function findMatchingContact(queryText, targetHint = "") {
    if (!state.contacts.length) return null;
    const normalize = (s) =>
      String(s || "")
        .toLowerCase()
        .replace(/(ને|નું|ના|ની|को|से|का|की|ne|ko|to)/g, " ")
        .replace(/\s+/g, " ")
        .trim();

    const haystacks = [normalize(targetHint), normalize(queryText)].filter(Boolean);
    for (const h of haystacks) {
      const exactOrPart = state.contacts.find((c) => {
        const n = normalize(c.name);
        const r = normalize(c.relation);
        return (n && h.includes(n)) || (r && h.includes(r)) || (n && n.includes(h) && h.length >= 2);
      });
      if (exactOrPart) return exactOrPart;
    }

    // Common Gujarati/Hindi/English relation aliases
    const combined = haystacks.join(" ");
    const aliasGroups = [
      ["દીકરો", "દીકરા", "beta", "son", "dikra", "dikro"],
      ["દીકરી", "beti", "daughter", "dikri"],
      ["doctor", "dr", "ડૉક્ટર", "ડોક્ટર", "डॉक्टर"],
      ["મમ્મી", "માતા", "mom", "mother", "mummy", "माँ"],
      ["પપ્પા", "પિતા", "dad", "father", "papa", "पापा"]
    ];
    for (const group of aliasGroups) {
      if (group.some((kw) => combined.includes(kw))) {
        const found = state.contacts.find((c) => {
          const rel = normalize(c.relation);
          const nm = normalize(c.name);
          return group.some((kw) => rel.includes(kw) || nm.includes(kw));
        });
        if (found) return found;
      }
    }
    return null;
  }

  function renderFamilyContacts() {
    if (!els.familyContactsList) return;
    els.familyContactsList.innerHTML = "";
    if (!state.contacts.length) {
      const empty = document.createElement("p");
      empty.style.color = "var(--text-muted)";
      empty.style.margin = "0.5rem 0 0";
      empty.textContent = "No family contacts saved yet. Add a Name, Relation, and 10-digit Number on the left.";
      els.familyContactsList.appendChild(empty);
      return;
    }

    state.contacts.forEach((c, index) => {
      const item = document.createElement("div");
      item.className = "contact-item";

      const info = document.createElement("div");
      const title = document.createElement("strong");
      title.textContent = `${c.name} (${c.relation})`;
      if (index === 0) {
        const badge = document.createElement("span");
        badge.textContent = " • SOS Primary";
        badge.style.color = "#ff8fa3";
        badge.style.fontSize = "0.82rem";
        title.appendChild(badge);
      }
      const phone = document.createElement("div");
      phone.style.color = "var(--text-muted)";
      phone.style.fontSize = "0.9rem";
      phone.textContent = `+91 ${c.phone}`;
      info.appendChild(title);
      info.appendChild(phone);

      const actions = document.createElement("div");
      actions.className = "contact-actions";

      const callLink = document.createElement("a");
      callLink.href = `tel:${formatTelNumber(c.phone)}`;
      callLink.className = "btn-call";
      callLink.textContent = "📞 Call";
      callLink.setAttribute("aria-label", `Call ${c.name}`);

      const waLink = document.createElement("a");
      const msg = state.lang === "gu-IN"
        ? `નમસ્તે ${c.name}, વાણી તરફથી સંદેશ.`
        : state.lang === "hi-IN"
        ? `नमस्ते ${c.name}, वाणी की ओर से संदेश।`
        : `Hello ${c.name}, message via Vani.`;
      waLink.href = `https://wa.me/${formatWaNumber(c.phone)}?text=${encodeURIComponent(msg)}`;
      waLink.target = "_blank";
      waLink.rel = "noopener noreferrer";
      waLink.className = "btn-whatsapp";
      waLink.textContent = "💬 WhatsApp";
      waLink.setAttribute("aria-label", `WhatsApp ${c.name}`);

      const delBtn = document.createElement("button");
      delBtn.type = "button";
      delBtn.className = "btn-danger-sm";
      delBtn.textContent = "✕";
      delBtn.setAttribute("aria-label", `Delete ${c.name}`);
      delBtn.addEventListener("click", () => {
        state.contacts = state.contacts.filter((itemC) => itemC.id !== c.id);
        saveContacts();
        renderFamilyContacts();
      });

      actions.append(callLink, waLink, delBtn);
      item.append(info, actions);
      els.familyContactsList.appendChild(item);
    });
  }

  function renderReminders() {
    if (!els.medicineList) return;
    els.medicineList.innerHTML = "";
    if (!state.reminders.length) {
      const empty = document.createElement("p");
      empty.style.color = "var(--text-muted)";
      empty.style.margin = "0.5rem 0 0";
      empty.textContent = "No active medicine reminders yet. Add one on the left or ask Vani by voice.";
      els.medicineList.appendChild(empty);
      return;
    }

    state.reminders.forEach((r) => {
      const row = document.createElement("div");
      row.className = "reminder-item";

      const info = document.createElement("div");
      const title = document.createElement("strong");
      title.textContent = `💊 ${r.name}`;
      const sub = document.createElement("div");
      sub.style.color = r.triggered ? "#6ee7b7" : "var(--text-muted)";
      sub.style.fontSize = "0.88rem";
      sub.textContent = r.triggered ? `Triggered • ${r.timeLabel}` : `Alarm at ${r.timeLabel}`;
      info.append(title, sub);

      const delBtn = document.createElement("button");
      delBtn.type = "button";
      delBtn.className = "btn-danger-sm";
      delBtn.textContent = "✕";
      delBtn.setAttribute("aria-label", `Remove ${r.name}`);
      delBtn.addEventListener("click", () => {
        state.reminders = state.reminders.filter((item) => item.id !== r.id);
        if (state.activeReminderId === r.id) {
          state.activeReminderId = null;
          els.medicineAlarmBanner?.classList.add("hidden");
        }
        saveReminders();
        renderReminders();
      });

      row.append(info, delBtn);
      els.medicineList.appendChild(row);
    });
  }

  function addMedicineReminder(name, delayMinutes) {
    const mins = Math.max(1, Number(delayMinutes) || 15);
    const triggerAt = Date.now() + mins * 60 * 1000;
    const timeLabel = new Date(triggerAt).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
    const reminder = {
      id: `${Date.now()}-${Math.random().toString(16).slice(2, 6)}`,
      name: (name || "દવા / Medicine").trim(),
      delayMinutes: mins,
      triggerAt,
      timeLabel,
      triggered: false
    };
    state.reminders = [reminder, ...state.reminders].slice(0, 12);
    saveReminders();
    renderReminders();
    return reminder;
  }

  function checkDueReminders() {
    const now = Date.now();
    let changed = false;
    state.reminders.forEach((r) => {
      if (!r.triggered && now >= r.triggerAt) {
        r.triggered = true;
        changed = true;
        state.activeReminderId = r.id;
        playAlarmChime(false);
        if (els.medicineAlarmBanner && els.medicineAlarmDesc) {
          els.medicineAlarmDesc.textContent = `${r.name} (${r.timeLabel})`;
          els.medicineAlarmBanner.classList.remove("hidden");
        }
        const spokenAlert = state.lang === "gu-IN"
          ? `દવા લેવાનો સમય થઈ ગયો છે: ${r.name}`
          : state.lang === "hi-IN"
          ? `दवा लेने का समय हो गया है: ${r.name}`
          : `Time to take your medicine: ${r.name}`;
        speakText(spokenAlert);
      }
    });
    if (changed) {
      saveReminders();
      renderReminders();
    }
  }

  function showActionBanner(title, desc, href, linkText) {
    if (!els.actionBanner || !els.actionBannerLink) return;
    els.actionBannerTitle.textContent = title;
    els.actionBannerDesc.textContent = desc;
    els.actionBannerLink.href = href;
    els.actionBannerLink.textContent = linkText;
    if (href.startsWith("tel:")) {
      els.actionBannerLink.removeAttribute("target");
    } else {
      els.actionBannerLink.target = "_blank";
    }
    els.actionBanner.classList.remove("hidden");
  }

  function triggerEmergencySos() {
    playAlarmChime(true);
    const primary = state.contacts[0];
    if (!primary) {
      const msg = state.lang === "gu-IN"
        ? "કૃપા કરીને પહેલા નીચે પરિવારના સંપર્કોમાં એક નંબર ઉમેરો."
        : state.lang === "hi-IN"
        ? "कृपया पहले नीचे परिवार के संपर्क में एक नंबर जोड़ें।"
        : "Please add at least one Family Contact below first for Emergency SOS.";
      if (els.replyText) els.replyText.textContent = msg;
      speakText(msg);
      document.getElementById("family-care")?.scrollIntoView({ behavior: "smooth" });
      document.getElementById("fc-name")?.focus();
      return;
    }

    const sosText = state.lang === "gu-IN"
      ? `🚨 ઇમરજન્સી SOS (${primary.name}): મને તાત્કાલિક મદદની જરૂર છે. કૃપા કરીને તરત ફોન કરો!`
      : state.lang === "hi-IN"
      ? `🚨 इमरजेंसी SOS (${primary.name}): मुझे तुरंत मदद की ज़रूरत है। कृपया अभी कॉल करें!`
      : `🚨 EMERGENCY SOS (${primary.name}): I need urgent help right now. Please call me immediately!`;

    const waUrl = `https://wa.me/${formatWaNumber(primary.phone)}?text=${encodeURIComponent(sosText)}`;
    const telUrl = `tel:${formatTelNumber(primary.phone)}`;

    if (els.sosBanner && els.sosBannerDesc && els.sosCallLink && els.sosWaLink) {
      els.sosBannerDesc.textContent = `Primary contact: ${primary.name} (${primary.relation}) • +91 ${primary.phone}`;
      els.sosCallLink.href = telUrl;
      els.sosWaLink.href = waUrl;
      els.sosBanner.classList.remove("hidden");
    }

    window.open(waUrl, "_blank", "noopener,noreferrer");
    const reply = state.lang === "gu-IN"
      ? `🚨 ${primary.name} ને ઇમરજન્સી SOS WhatsApp સંદેશ તૈયાર કરીને મોકલી રહ્યો છું.`
      : state.lang === "hi-IN"
      ? `🚨 ${primary.name} को इमरजेंसी SOS WhatsApp संदेश भेजा जा रहा है।`
      : `🚨 Sending Emergency SOS WhatsApp alert to ${primary.name}.`;
    if (els.replyText) els.replyText.textContent = reply;
    speakText(reply);
  }

  function startFocusTimer(totalSeconds) {
    if (!els.focusBanner || !els.focusTimerText) return;
    clearInterval(state.focusInterval);
    state.focusSeconds = totalSeconds;
    state.focusPaused = false;
    if (els.focusPauseBtn) els.focusPauseBtn.textContent = "Pause";
    els.focusBanner.classList.remove("hidden");
    const render = () => {
      const m = String(Math.floor(state.focusSeconds / 60)).padStart(2, "0");
      const s = String(state.focusSeconds % 60).padStart(2, "0");
      els.focusTimerText.textContent = `${m}:${s}`;
    };
    render();
    state.focusInterval = setInterval(() => {
      if (state.focusPaused) return;
      if (state.focusSeconds <= 1) {
        clearInterval(state.focusInterval);
        els.focusBanner.classList.add("hidden");
        playAlarmChime(false);
        speakText(
          state.lang === "gu-IN"
            ? "શાબાશ! તમારો 60 મિનિટનો અભ્યાસ ફોકસ સમય પૂર્ણ થયો છે."
            : "Great job! Your 60-minute study focus session is complete."
        );
      } else {
        state.focusSeconds -= 1;
        render();
      }
    }, 1000);
  }

  function updateClock() {
    if (!els.clockLabel) return;
    els.clockLabel.textContent = new Date().toLocaleTimeString([], {
      hour: "2-digit",
      minute: "2-digit",
      second: "2-digit"
    });
  }

  function initTelemetry() {
    if (els.bridgeBadge) {
      const hasBridge = typeof window.AndroidBridge !== "undefined" && window.AndroidBridge !== null;
      els.bridgeBadge.textContent = hasBridge ? "ANDROID BRIDGE: READY" : "WEB MODE • ACTIVE";
    }
    if ("getBattery" in navigator && typeof navigator.getBattery === "function") {
      navigator.getBattery().then((bat) => {
        const updateBat = () => {
          state.batteryPercent = `${Math.round(bat.level * 100)}%`;
          if (els.batteryLabel) els.batteryLabel.textContent = `BAT ${state.batteryPercent}`;
        };
        updateBat();
        bat.addEventListener("levelchange", updateBat);
      }).catch(() => {});
    }
    updateClock();
    setInterval(updateClock, 1000);
    setInterval(checkDueReminders, 1000);
  }

  function setPhase(phase) {
    const s = STRINGS[state.lang] || STRINGS["gu-IN"];
    state.isListening = phase === "listening";
    state.isSpeaking = phase === "speaking";

    if (els.orbShell) {
      els.orbShell.classList.remove("is-listening", "is-thinking", "is-speaking");
      if (phase === "listening") els.orbShell.classList.add("is-listening");
      if (phase === "thinking") els.orbShell.classList.add("is-thinking");
      if (phase === "speaking") els.orbShell.classList.add("is-speaking");
    }
    els.micBtn?.classList.toggle("is-listening", phase === "listening");
    if (els.statusDot) {
      els.statusDot.style.background =
        phase === "listening" ? "#ef4444" :
        phase === "thinking" ? "#a855f7" : "#10b981";
    }
    if (els.statusText) {
      els.statusText.textContent =
        phase === "listening" ? s.statusListening :
        phase === "thinking" ? s.statusThinking :
        phase === "speaking" ? s.statusSpeaking : s.statusReady;
    }
  }

  function speakText(text) {
    if (!("speechSynthesis" in window) || !text) {
      setPhase("idle");
      return;
    }
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = state.lang;
    utter.rate = state.mode === "elder" ? 0.85 : 1.0;
    utter.onstart = () => setPhase("speaking");
    utter.onend = () => setPhase("idle");
    utter.onerror = () => setPhase("idle");
    window.speechSynthesis.speak(utter);
  }

  function detectLocalIntent(rawText) {
    const lower = rawText.toLowerCase();
    const matchedContact = findMatchingContact(rawText, "");

    if (lower.includes("sos") || lower.includes("ઇમરજન્સી") || lower.includes("इमरजेंसी") || lower.includes("emergency")) {
      return { action: "emergency_sos", target: matchedContact?.name || "SOS", message: "", reply: "" };
    }
    if (lower.includes("whatsapp") || lower.includes("વોટ્સએપ") || lower.includes("व्हाट्सएप")) {
      return {
        action: "whatsapp_message",
        target: matchedContact?.name || "",
        message: rawText,
        reply: ""
      };
    }
    if (lower.includes("ફોન") || lower.includes("કૉલ") || lower.includes("કોલ") || lower.includes("call") || lower.includes("कॉल") || lower.includes("फोन")) {
      return {
        action: "call",
        target: matchedContact?.name || "",
        message: "",
        reply: ""
      };
    }
    if (lower.includes("દવા") || lower.includes("medicine") || lower.includes("दवा") || lower.includes("reminder")) {
      const mins = parseInt((rawText.match(/\d+/) || ["15"])[0], 10);
      return { action: "set_reminder", target: "દવા / Medicine", message: String(mins), reply: "" };
    }
    if (lower.includes("focus") || lower.includes("ફોકસ") || lower.includes("फोकस")) {
      return { action: "focus_mode", target: "60", message: "", reply: "" };
    }
    if (lower.includes("battery") || lower.includes("બેટરી") || lower.includes("बैटरी")) {
      return { action: "battery", target: "", message: "", reply: `Device battery is ${state.batteryPercent}.` };
    }
    return null;
  }

  async function askGeminiServer(userText) {
    const resp = await fetch("/api/chat", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        prompt: userText,
        mode: state.mode,
        language: state.lang,
        contacts: state.contacts.map((c) => ({ name: c.name, relation: c.relation }))
      })
    });
    if (!resp.ok) throw new Error(`HTTP_${resp.status}`);
    return await resp.json();
  }

  async function executeCommand(userText, explicitAction = "", explicitTarget = "") {
    if (els.userText) els.userText.textContent = userText;
    setPhase("thinking");

    if (explicitAction === "call_first") {
      const first = state.contacts[0];
      if (!first) {
        const msg = "Please add a Family Contact below first so Vani can call them.";
        if (els.replyText) els.replyText.textContent = msg;
        speakText(msg);
        document.getElementById("family-care")?.scrollIntoView({ behavior: "smooth" });
        return;
      }
      explicitAction = "call";
      explicitTarget = first.name;
    } else if (explicitAction === "whatsapp_first") {
      const first = state.contacts[0];
      if (!first) {
        const msg = "Please add a Family Contact below first to send a WhatsApp message.";
        if (els.replyText) els.replyText.textContent = msg;
        speakText(msg);
        document.getElementById("family-care")?.scrollIntoView({ behavior: "smooth" });
        return;
      }
      explicitAction = "whatsapp_message";
      explicitTarget = first.name;
    } else if (explicitAction === "scroll_medicine") {
      document.getElementById("medicine-care")?.scrollIntoView({ behavior: "smooth" });
      document.getElementById("med-name")?.focus();
      setPhase("idle");
      return;
    }

    let payload;
    const localIntent = explicitAction ? { action: explicitAction, target: explicitTarget, message: "", reply: "" } : detectLocalIntent(userText);

    if (localIntent && localIntent.action !== "chat") {
      payload = localIntent;
    } else {
      try {
        payload = await askGeminiServer(userText);
      } catch {
        payload = localIntent || {
          action: "chat",
          target: "",
          message: "",
          reply: state.lang === "gu-IN"
            ? `તમારો સંદેશ મળ્યો: "${userText}". લાઇવ AI જવાબ માટે Vercel માં VITE_GEMINI_API_KEY અથવા GEMINI_API_KEY સેટ કરો.`
            : state.lang === "hi-IN"
            ? `आपका संदेश प्राप्त हुआ: "${userText}". लाइव AI उत्तर के लिए Vercel में VITE_GEMINI_API_KEY जोड़ें।`
            : `Received: "${userText}". Configure GEMINI_API_KEY or VITE_GEMINI_API_KEY in Vercel for live AI replies.`
        };
      }
    }

    // Resolve matched contact for call / WhatsApp actions
    if (payload.action === "call") {
      const contact = findMatchingContact(userText, payload.target) || state.contacts[0];
      if (contact) {
        const telUrl = `tel:${formatTelNumber(contact.phone)}`;
        payload.target = contact.name;
        payload.reply = payload.reply || (
          state.lang === "gu-IN"
            ? `${contact.name} (${contact.relation}) ને ફોન લગાવી રહી છું.`
            : state.lang === "hi-IN"
            ? `${contact.name} (${contact.relation}) को कॉल लगा रही हूँ।`
            : `Calling ${contact.name} (${contact.relation}) now.`
        );
        showActionBanner(`📞 Call ${contact.name}`, `+91 ${contact.phone}`, telUrl, "Call Now");
        window.location.href = telUrl;
      } else {
        payload.reply = "No saved contact matched. Add your contact in Family Contacts below.";
        document.getElementById("family-care")?.scrollIntoView({ behavior: "smooth" });
      }
    } else if (payload.action === "whatsapp_message" || payload.action === "whatsapp_video_call") {
      const contact = findMatchingContact(userText, payload.target) || state.contacts[0];
      if (contact) {
        const msgText = payload.message && payload.message !== userText
          ? payload.message
          : (state.lang === "gu-IN"
            ? `નમસ્તે ${contact.name}, હું વાણી એપથી મેસેજ મોકલી રહ્યો છું.`
            : state.lang === "hi-IN"
            ? `नमस्ते ${contact.name}, वाणी से संदेश।`
            : `Hello ${contact.name}, messaging you from Vani.`);
        const waUrl = `https://wa.me/${formatWaNumber(contact.phone)}?text=${encodeURIComponent(msgText)}`;
        payload.target = contact.name;
        payload.reply = payload.reply || (
          state.lang === "gu-IN"
            ? `${contact.name} (${contact.relation}) માટે WhatsApp ખોલી રહી છું.`
            : state.lang === "hi-IN"
            ? `${contact.name} (${contact.relation}) के लिए WhatsApp खोल रही हूँ।`
            : `Opening WhatsApp for ${contact.name} (${contact.relation}).`
        );
        showActionBanner(`💬 WhatsApp ${contact.name}`, msgText, waUrl, "Open WhatsApp");
        window.open(waUrl, "_blank", "noopener,noreferrer");
      } else {
        const waFallback = `https://wa.me/?text=${encodeURIComponent(userText)}`;
        payload.reply = "Opening WhatsApp. Save a family contact below for direct 1-tap messaging.";
        showActionBanner("💬 Open WhatsApp", userText, waFallback, "Open WhatsApp");
        window.open(waFallback, "_blank", "noopener,noreferrer");
      }
    } else if (payload.action === "emergency_sos") {
      if (els.jsonPreview) els.jsonPreview.textContent = JSON.stringify(payload, null, 2);
      triggerEmergencySos();
      return;
    } else if (payload.action === "set_reminder") {
      const mins = parseInt(payload.message, 10) || 15;
      const added = addMedicineReminder(payload.target || "દવા / Medicine", mins);
      payload.reply = payload.reply || (
        state.lang === "gu-IN"
          ? `💊 ${added.name} નું રિમાઇન્ડર ${mins} મિનિટ માટે (${added.timeLabel}) સેટ થઈ ગયું છે.`
          : state.lang === "hi-IN"
          ? `💊 ${added.name} का रिमाइंडर ${mins} मिनट बाद (${added.timeLabel}) सेट किया गया है।`
          : `💊 Reminder set for ${added.name} in ${mins} min (${added.timeLabel}).`
      );
    } else if (payload.action === "focus_mode") {
      startFocusTimer(60 * 60);
      payload.reply = payload.reply || (
        state.lang === "gu-IN"
          ? "⏱️ 60 મિનિટનો સ્ટુડન્ટ ફોકસ મોડ શરૂ થઈ ગયો છે."
          : state.lang === "hi-IN"
          ? "⏱️ 60 मिनट का फोकस मोड शुरू हो गया है।"
          : "⏱️ 60-minute Student Focus Mode started."
      );
    } else if (payload.action === "battery") {
      payload.reply = state.lang === "gu-IN"
        ? `હાલમાં ડિવાઇસ બેટરી ${state.batteryPercent} છે.`
        : state.lang === "hi-IN"
        ? `वर्तमान बैटरी स्तर ${state.batteryPercent} है।`
        : `Current device battery level is ${state.batteryPercent}.`;
    }

    if (els.replyText) els.replyText.textContent = payload.reply;
    if (els.jsonPreview) els.jsonPreview.textContent = JSON.stringify(payload, null, 2);

    if (typeof window.AndroidBridge !== "undefined" && window.AndroidBridge?.executeAction) {
      window.AndroidBridge.executeAction(JSON.stringify(payload));
    }

    speakText(payload.reply);
  }

  function toggleListening() {
    if (state.isSpeaking && "speechSynthesis" in window) {
      window.speechSynthesis.cancel();
      setPhase("idle");
    }

    const SpeechRec = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SpeechRec) {
      const s = STRINGS[state.lang] || STRINGS["en-IN"];
      executeCommand(s.defaultUser, "chat", "");
      return;
    }

    if (state.isListening && recognition) {
      recognition.stop();
      setPhase("idle");
      return;
    }

    recognition = new SpeechRec();
    recognition.lang = state.lang;
    recognition.continuous = false;
    recognition.interimResults = false;

    recognition.onstart = () => setPhase("listening");
    recognition.onresult = (event) => {
      const spoken = event.results?.[0]?.[0]?.transcript?.trim();
      if (spoken) executeCommand(spoken);
      else setPhase("idle");
    };
    recognition.onerror = () => setPhase("idle");
    recognition.onend = () => {
      if (state.isListening) setPhase("idle");
    };
    recognition.start();
  }

  function renderUI() {
    const s = STRINGS[state.lang] || STRINGS["gu-IN"];
    document.documentElement.lang = state.lang.split("-")[0];
    document.body.classList.toggle("mode-elder", state.mode === "elder");

    if (els.elderBtn) {
      els.elderBtn.textContent = s.modeElder;
      els.elderBtn.classList.toggle("is-active", state.mode === "elder");
      els.elderBtn.setAttribute("aria-pressed", String(state.mode === "elder"));
    }
    if (els.studentBtn) {
      els.studentBtn.textContent = s.modeStudent;
      els.studentBtn.classList.toggle("is-active", state.mode === "student");
      els.studentBtn.setAttribute("aria-pressed", String(state.mode === "student"));
    }
    if (els.heroTitle) els.heroTitle.textContent = s.heroTitle;
    if (els.heroSubtitle) els.heroSubtitle.textContent = s.heroSubtitle;
    if (els.statusText) els.statusText.textContent = s.statusReady;
    if (els.userLabel) els.userLabel.textContent = s.userLabel;
    if (els.replyLabel) els.replyLabel.textContent = s.replyLabel;
    if (els.userText) els.userText.textContent = s.defaultUser;
    if (els.replyText) els.replyText.textContent = state.mode === "elder" ? s.defaultReplyElder : s.defaultReplyStudent;
    if (els.commandInput) els.commandInput.placeholder = s.placeholder;
    if (els.sendBtn) els.sendBtn.textContent = s.sendBtn;

    if (els.quickPills) {
      const items = state.mode === "elder" ? s.quickElder : s.quickStudent;
      els.quickPills.innerHTML = "";
      items.forEach((item) => {
        const btn = document.createElement("button");
        btn.type = "button";
        btn.className = "pill-btn";
        btn.textContent = item.label;
        btn.addEventListener("click", () => executeCommand(item.label, item.action, item.target));
        els.quickPills.appendChild(btn);
      });
    }
  }

  function initFamilyContactForm() {
    if (!els.familyContactForm) return;
    const nameEl = document.getElementById("fc-name");
    const relEl = document.getElementById("fc-relation");
    const phoneEl = document.getElementById("fc-phone");

    const setErr = (input, errId, msg) => {
      const err = document.getElementById(errId);
      if (input) input.setAttribute("aria-invalid", msg ? "true" : "false");
      if (err) err.textContent = msg || "";
    };

    els.familyContactForm.addEventListener("submit", (e) => {
      e.preventDefault();
      const name = (nameEl?.value || "").trim();
      const relation = (relEl?.value || "").trim();
      const digits = (phoneEl?.value || "").replace(/\D/g, "");
      let valid = true;

      if (name.length < 2) {
        setErr(nameEl, "err-fc-name", "Enter a contact name (at least 2 characters).");
        valid = false;
      } else setErr(nameEl, "err-fc-name", "");

      if (relation.length < 2) {
        setErr(relEl, "err-fc-relation", "Enter relation (e.g., દીકરો, doctor).");
        valid = false;
      } else setErr(relEl, "err-fc-relation", "");

      if (digits.length !== 10) {
        setErr(phoneEl, "err-fc-phone", "Enter a valid 10-digit mobile number.");
        valid = false;
      } else setErr(phoneEl, "err-fc-phone", "");

      if (!valid) return;

      state.contacts.push({
        id: `${Date.now()}`,
        name,
        relation,
        phone: digits
      });
      saveContacts();
      renderFamilyContacts();
      els.familyContactForm.reset();
    });
  }

  function initMedicineForm() {
    const chipButtons = document.querySelectorAll(".chip-btn[data-delay]");
    chipButtons.forEach((btn) => {
      btn.addEventListener("click", () => {
        chipButtons.forEach((b) => b.classList.remove("is-active"));
        btn.classList.add("is-active");
        state.selectedDelayMin = Number(btn.getAttribute("data-delay")) || 15;
      });
    });

    els.testAlarmBtn?.addEventListener("click", () => {
      playAlarmChime(false);
      speakText(
        state.lang === "gu-IN"
          ? "આ દવાના એલાર્મનો અવાજ છે."
          : state.lang === "hi-IN"
          ? "यह दवा अलार्म की आवाज़ है।"
          : "This is your medicine reminder alert chime."
      );
    });

    els.medicineTakenBtn?.addEventListener("click", () => {
      els.medicineAlarmBanner?.classList.add("hidden");
      if (state.activeReminderId) {
        state.reminders = state.reminders.filter((r) => r.id !== state.activeReminderId);
        state.activeReminderId = null;
        saveReminders();
        renderReminders();
      }
    });

    if (!els.medicineForm) return;
    const medInput = document.getElementById("med-name");
    const errMed = document.getElementById("err-med-name");
    els.medicineForm.addEventListener("submit", (e) => {
      e.preventDefault();
      const name = (medInput?.value || "").trim();
      if (name.length < 2) {
        medInput?.setAttribute("aria-invalid", "true");
        if (errMed) errMed.textContent = "Please enter a medicine name (at least 2 characters).";
        return;
      }
      medInput?.setAttribute("aria-invalid", "false");
      if (errMed) errMed.textContent = "";
      addMedicineReminder(name, state.selectedDelayMin);
      els.medicineForm.reset();
    });
  }

  function initPwa() {
    if ("serviceWorker" in navigator) {
      navigator.serviceWorker.register("/sw.js").catch(() => {});
    }
    window.addEventListener("beforeinstallprompt", (e) => {
      e.preventDefault();
      state.deferredInstallPrompt = e;
      els.pwaInstallBtn?.classList.remove("hidden");
    });
    els.pwaInstallBtn?.addEventListener("click", async () => {
      if (!state.deferredInstallPrompt) return;
      state.deferredInstallPrompt.prompt();
      await state.deferredInstallPrompt.userChoice;
      state.deferredInstallPrompt = null;
      els.pwaInstallBtn.classList.add("hidden");
    });
  }

  function initCookieBanner() {
    if (!els.cookieBanner) return;
    if (!localStorage.getItem("vani_cookie_consent")) {
      els.cookieBanner.classList.remove("hidden");
    }
    const saveChoice = (choice) => {
      localStorage.setItem("vani_cookie_consent", choice);
      els.cookieBanner.classList.add("hidden");
    };
    els.cookieAccept?.addEventListener("click", () => saveChoice("all"));
    els.cookieEssential?.addEventListener("click", () => saveChoice("essential"));
    els.cookieReopen?.addEventListener("click", () => els.cookieBanner.classList.remove("hidden"));
  }

  function initContactFormValidation() {
    if (!els.contactForm) return;
    const nameInput = document.getElementById("contact-name");
    const emailInput = document.getElementById("contact-email");
    const phoneInput = document.getElementById("contact-phone");
    const msgInput = document.getElementById("contact-message");
    const successBox = document.getElementById("contact-success");

    const setErr = (input, errId, msg) => {
      const el = document.getElementById(errId);
      if (!input || !el) return;
      input.setAttribute("aria-invalid", msg ? "true" : "false");
      el.textContent = msg || "";
    };

    els.contactForm.addEventListener("submit", (e) => {
      e.preventDefault();
      let valid = true;

      if ((nameInput?.value || "").trim().length < 2) {
        setErr(nameInput, "err-name", "Please enter at least 2 characters for your name.");
        valid = false;
      } else setErr(nameInput, "err-name", "");

      if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test((emailInput?.value || "").trim())) {
        setErr(emailInput, "err-email", "Please enter a valid email address.");
        valid = false;
      } else setErr(emailInput, "err-email", "");

      const phoneVal = (phoneInput?.value || "").trim();
      const digits = phoneVal.replace(/\D/g, "");
      if (phoneVal && (digits.length < 7 || digits.length > 15)) {
        setErr(phoneInput, "err-phone", "Phone number must contain 7 to 15 digits.");
        valid = false;
      } else setErr(phoneInput, "err-phone", "");

      if ((msgInput?.value || "").trim().length < 10) {
        setErr(msgInput, "err-message", "Please enter a message of at least 10 characters.");
        valid = false;
      } else setErr(msgInput, "err-message", "");

      if (valid && successBox) {
        successBox.classList.remove("hidden");
        els.contactForm.reset();
      }
    });
  }

  els.orbShell?.addEventListener("click", toggleListening);
  els.statusPillBtn?.addEventListener("click", toggleListening);
  els.micBtn?.addEventListener("click", toggleListening);
  els.instantSosBtn?.addEventListener("click", triggerEmergencySos);
  els.actionBannerClose?.addEventListener("click", () => els.actionBanner?.classList.add("hidden"));

  els.openApkBtn?.addEventListener("click", () => els.apkModal?.classList.remove("hidden"));
  els.closeApkBtn?.addEventListener("click", () => els.apkModal?.classList.add("hidden"));

  els.langSelect?.addEventListener("change", (e) => {
    state.lang = e.target.value;
    renderUI();
  });
  els.elderBtn?.addEventListener("click", () => {
    state.mode = "elder";
    renderUI();
  });
  els.studentBtn?.addEventListener("click", () => {
    state.mode = "student";
    renderUI();
  });
  els.sendBtn?.addEventListener("click", () => {
    const val = els.commandInput?.value?.trim();
    if (!val) return;
    els.commandInput.value = "";
    executeCommand(val);
  });
  els.commandInput?.addEventListener("keydown", (e) => {
    if (e.key === "Enter") {
      e.preventDefault();
      els.sendBtn?.click();
    }
  });
  els.sosDismissBtn?.addEventListener("click", () => els.sosBanner?.classList.add("hidden"));
  els.focusPauseBtn?.addEventListener("click", () => {
    state.focusPaused = !state.focusPaused;
    if (els.focusPauseBtn) els.focusPauseBtn.textContent = state.focusPaused ? "Resume" : "Pause";
  });
  els.focusStopBtn?.addEventListener("click", () => {
    clearInterval(state.focusInterval);
    els.focusBanner?.classList.add("hidden");
  });

  loadStoredState();
  initTelemetry();
  initFamilyContactForm();
  initMedicineForm();
  initPwa();
  initCookieBanner();
  initContactFormValidation();
  renderFamilyContacts();
  renderReminders();
  renderUI();
})();
