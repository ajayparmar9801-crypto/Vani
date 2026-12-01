(() => {
  const STRINGS = {
    "gu-IN": {
      heroTitle: "વાણી — તમારો સ્માર્ટ પરિવાર અને અભ્યાસ સાથી",
      heroSubtitle: "વડીલ સંભાળ મોડ અને વિદ્યાર્થી મોડ સાથે ગુજરાતી, હિન્દી અને અંગ્રેજીમાં અવાજ નિયંત્રણ, WhatsApp, SOS અને ફોકસ ટાઇમર.",
      modeElder: "👴 વડીલ મોડ",
      modeStudent: "🎓 વિદ્યાર્થી મોડ",
      statusReady: "તૈયાર • બોલવા માટે માઇક દબાવો",
      statusListening: "સાંભળી રહ્યો છું…",
      statusSpeaking: "વાણી બોલી રહી છે…",
      userLabel: "તમે કહ્યું…",
      replyLabel: "વાણીનો જવાબ",
      placeholder: "ગુજરાતીમાં કમાન્ડ લખો (ઉદા. ટોર્ચ ચાલુ કરો, WhatsApp મેસેજ)...",
      sendBtn: "મોકલો",
      defaultUser: "હેલો વાણી, આજે કેમ છો?",
      defaultReplyElder: "નમસ્તે! હું વાણી છું. તમે મને કૉલ કરવા, દવાનું રિમાઇન્ડર મૂકવા અથવા ટોર્ચ ચાલુ કરવા કહી શકો છો.",
      defaultReplyStudent: "હેલો! સ્ટુડન્ટ મોડ તૈયાર છે. તમે વિષય સમજવા, નોટ્સનો સારાંશ લેવા અથવા 60 મિનિટ ફોકસ મોડ શરૂ કરી શકો છો.",
      quickElder: [
        { action: "call", target: "Family", label: "📞 પરિવારને કૉલ" },
        { action: "whatsapp_video_call", target: "Family", label: "📹 WhatsApp વિડિયો કૉલ" },
        { action: "set_reminder", target: "દવા", label: "💊 દવાનું રિમાઇન્ડર" },
        { action: "emergency_sos", target: "SOS", label: "🚨 ઇમરજન્સી SOS" },
        { action: "flashlight", target: "on", label: "🔦 ટોર્ચ ચાલુ/બંધ" }
      ],
      quickStudent: [
        { action: "focus_mode", target: "60", label: "⏱️ 1 કલાક ફોકસ મોડ" },
        { action: "chat", target: "Photosynthesis", label: "📚 વિષય સમજાવો" },
        { action: "chat", target: "Summary", label: "📝 પાઠનો સારાંશ" },
        { action: "whatsapp_message", target: "Study Group", label: "💬 WhatsApp નોટ્સ" },
        { action: "battery", target: "", label: "🔋 બેટરી તપાસો" }
      ]
    },
    "hi-IN": {
      heroTitle: "वाणी — आपका स्मार्ट परिवार और पढ़ाई साथी",
      heroSubtitle: "बुज़ुर्ग देखभाल मोड और छात्र मोड के साथ हिंदी, गुजराती और अंग्रेज़ी में वॉइस कंट्रोल, WhatsApp, SOS और फोकस टाइमर।",
      modeElder: "👴 बुज़ुर्ग मोड",
      modeStudent: "🎓 छात्र मोड",
      statusReady: "तैयार • बोलने के लिए माइक दबाएँ",
      statusListening: "सुन रहा हूँ…",
      statusSpeaking: "वाणी बोल रही है…",
      userLabel: "आपने कहा…",
      replyLabel: "वाणी का उत्तर",
      placeholder: "हिंदी में कमांड लिखें (जैसे टॉर्च चालू करें, बैटरी बताएं)...",
      sendBtn: "भेजें",
      defaultUser: "नमस्ते वाणी, क्या हाल है?",
      defaultReplyElder: "नमस्ते! मैं वाणी हूँ। आप मुझसे कॉल करने, दवा का रिमाइंडर लगाने या SOS भेजने के लिए कह सकते हैं।",
      defaultReplyStudent: "नमस्ते! छात्र मोड तैयार है। आप कोई विषय समझ सकते हैं या 60 मिनट का फोकस मोड शुरू कर सकते हैं।",
      quickElder: [
        { action: "call", target: "Family", label: "📞 परिवार को कॉल" },
        { action: "whatsapp_video_call", target: "Family", label: "📹 WhatsApp वीडियो कॉल" },
        { action: "set_reminder", target: "दवा", label: "💊 दवा रिमाइंडर" },
        { action: "emergency_sos", target: "SOS", label: "🚨 इमरजेंसी SOS" },
        { action: "flashlight", target: "on", label: "🔦 टॉर्च चालू/बंद" }
      ],
      quickStudent: [
        { action: "focus_mode", target: "60", label: "⏱️ 1 घंटा फोकस मोड" },
        { action: "chat", target: "Photosynthesis", label: "📚 विषय समझाएँ" },
        { action: "chat", target: "Summary", label: "📝 पाठ का सारांश" },
        { action: "whatsapp_message", target: "Study Group", label: "💬 WhatsApp नोट्स" },
        { action: "battery", target: "", label: "🔋 बैटरी जाँचें" }
      ]
    },
    "en-IN": {
      heroTitle: "Vani — Your Smart Family & Study Voice Companion",
      heroSubtitle: "Dedicated Elder Care Mode and Student Mode with multilingual voice control, WhatsApp messaging, SOS alerts, and a 1-hour focus timer.",
      modeElder: "👴 Elder Mode",
      modeStudent: "🎓 Student Mode",
      statusReady: "READY • Tap mic or run a quick action",
      statusListening: "Listening…",
      statusSpeaking: "Speaking…",
      userLabel: "You said…",
      replyLabel: "Vani Reply",
      placeholder: "Type a command (e.g., WhatsApp message, battery, focus mode)...",
      sendBtn: "Send",
      defaultUser: "Hello Vani, what can you do?",
      defaultReplyElder: "Hello! Elder Mode is active with calm speech, large text, medicine reminders, family calls, and one-tap SOS.",
      defaultReplyStudent: "Hi! Student Mode is active. Ask me to explain topics, summarize notes, or start a 60-minute focus session.",
      quickElder: [
        { action: "call", target: "Family", label: "📞 Call Family" },
        { action: "whatsapp_video_call", target: "Family", label: "📹 WhatsApp Video" },
        { action: "set_reminder", target: "Medicine", label: "💊 Medicine Reminder" },
        { action: "emergency_sos", target: "SOS", label: "🚨 Emergency SOS" },
        { action: "flashlight", target: "on", label: "🔦 Torch Control" }
      ],
      quickStudent: [
        { action: "focus_mode", target: "60", label: "⏱️ 1h Focus Mode" },
        { action: "chat", target: "Photosynthesis", label: "📚 Explain Topic" },
        { action: "chat", target: "Summary", label: "📝 Summarize Notes" },
        { action: "whatsapp_message", target: "Study Group", label: "💬 WhatsApp Notes" },
        { action: "battery", target: "", label: "🔋 Check Battery" }
      ]
    }
  };

  let state = {
    lang: "gu-IN",
    mode: "elder",
    torchOn: false,
    batteryPercent: "100%",
    focusSeconds: 0,
    focusInterval: null
  };

  const els = {
    bridgeBadge: document.getElementById("bridge-badge"),
    batteryLabel: document.getElementById("battery-label"),
    clockLabel: document.getElementById("clock-label"),
    langSelect: document.getElementById("lang-select"),
    elderBtn: document.getElementById("mode-elder-btn"),
    studentBtn: document.getElementById("mode-student-btn"),
    orbShell: document.getElementById("orb-shell"),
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
    sosBanner: document.getElementById("sos-banner"),
    sosDismissBtn: document.getElementById("sos-dismiss-btn"),
    focusBanner: document.getElementById("focus-banner"),
    focusTimerText: document.getElementById("focus-timer-text"),
    focusStopBtn: document.getElementById("focus-stop-btn"),
    cookieBanner: document.getElementById("cookie-banner"),
    cookieAccept: document.getElementById("cookie-accept-btn"),
    cookieEssential: document.getElementById("cookie-essential-btn"),
    cookieReopen: document.getElementById("reopen-cookie-btn"),
    contactForm: document.getElementById("contact-form")
  };

  function updateClock() {
    if (!els.clockLabel) return;
    const now = new Date();
    els.clockLabel.textContent = now.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit", second: "2-digit" });
  }

  function initTelemetry() {
    if (els.bridgeBadge) {
      const hasBridge = typeof window.AndroidBridge !== "undefined" && window.AndroidBridge !== null;
      els.bridgeBadge.textContent = hasBridge ? "ANDROID BRIDGE: READY" : "WEB MODE";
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
  }

  function setOrbState(phase) {
    if (!els.orbShell || !els.statusText) return;
    const s = STRINGS[state.lang] || STRINGS["gu-IN"];
    els.orbShell.classList.remove("is-listening", "is-speaking");
    els.micBtn?.classList.remove("is-listening");
    if (phase === "listening") {
      els.orbShell.classList.add("is-listening");
      els.micBtn?.classList.add("is-listening");
      els.statusText.textContent = s.statusListening;
    } else if (phase === "speaking") {
      els.orbShell.classList.add("is-speaking");
      els.statusText.textContent = s.statusSpeaking;
    } else {
      els.statusText.textContent = s.statusReady;
    }
  }

  function speakText(text) {
    if (!("speechSynthesis" in window) || !text) return;
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = state.lang;
    utter.rate = state.mode === "elder" ? 0.85 : 1.0;
    utter.onstart = () => setOrbState("speaking");
    utter.onend = () => setOrbState("idle");
    utter.onerror = () => setOrbState("idle");
    window.speechSynthesis.speak(utter);
  }

  function buildCommandFromInput(rawText, explicitAction, explicitTarget) {
    const lower = rawText.toLowerCase();
    let action = explicitAction || "chat";
    let target = explicitTarget || "";
    let message = "";

    if (!explicitAction) {
      if (lower.includes("whatsapp") || lower.includes("વોટ્સએપ")) {
        action = lower.includes("video") || lower.includes("વિડિયો") ? "whatsapp_video_call" : "whatsapp_message";
        target = "Family";
        message = rawText;
      } else if (lower.includes("call") || lower.includes("કોલ") || lower.includes("कॉल")) {
        action = "call";
        target = "Family";
      } else if (lower.includes("torch") || lower.includes("flashlight") || lower.includes("ટોર્ચ") || lower.includes("टॉर्च")) {
        action = "flashlight";
        state.torchOn = !state.torchOn;
        target = state.torchOn ? "on" : "off";
      } else if (lower.includes("battery") || lower.includes("બેટરી") || lower.includes("बैटरी")) {
        action = "battery";
      } else if (lower.includes("sos") || lower.includes("ઇમરજન્સી") || lower.includes("इमरजेंसी")) {
        action = "emergency_sos";
        target = "SOS";
      } else if (lower.includes("focus") || lower.includes("ફોકસ") || lower.includes("फोकस")) {
        action = "focus_mode";
        target = "60";
      } else if (lower.includes("medicine") || lower.includes("દવા") || lower.includes("दवा")) {
        action = "set_reminder";
        target = state.lang === "en-IN" ? "Medicine" : "દવા";
      }
    }

    const replyMap = {
      "gu-IN": {
        call: `${target || "પરિવાર"} ને કૉલ કરી રહ્યો છું.`,
        whatsapp_message: "WhatsApp સંદેશ તૈયાર છે.",
        whatsapp_video_call: "WhatsApp વિડિયો કૉલ ખોલી રહ્યો છું.",
        flashlight: "ટોર્ચ માટે Android Native Bridge જરૂરી છે.",
        battery: `હાલમાં ડિવાઇસ બેટરી ${state.batteryPercent} છે.`,
        emergency_sos: "🚨 ઇમરજન્સી SOS કાર્ડ સક્રિય કર્યું છે.",
        focus_mode: "⏱️ 60 મિનિટનો ફોકસ મોડ શરૂ થઈ ગયો છે.",
        set_reminder: "💊 દવાનું રિમાઇન્ડર સ્થાનિક સ્ટોરેજમાં સેવ થયું છે.",
        chat: `તમારો પ્રશ્ન સમજાયો: "${rawText}". Android એપમાં સંપૂર્ણ Gemini જવાબ મળે છે.`
      },
      "hi-IN": {
        call: `${target || "परिवार"} को कॉल किया जा रहा है।`,
        whatsapp_message: "WhatsApp संदेश तैयार है।",
        whatsapp_video_call: "WhatsApp वीडियो कॉल खोल रहे हैं।",
        flashlight: "टॉर्च नियंत्रण के लिए Android Native Bridge आवश्यक है।",
        battery: `वर्तमान बैटरी स्तर ${state.batteryPercent} है।`,
        emergency_sos: "🚨 इमरजेंसी SOS अलर्ट सक्रिय हो गया है।",
        focus_mode: "⏱️ 60 मिनट का फोकस मोड शुरू हो गया है।",
        set_reminder: "💊 दवा रिमाइंडर सेव कर लिया गया है।",
        chat: `आपका संदेश प्राप्त हुआ: "${rawText}".`
      },
      "en-IN": {
        call: `Initiating call to ${target || "Family"}.`,
        whatsapp_message: "Opening WhatsApp with your prepared message.",
        whatsapp_video_call: "Opening WhatsApp chat for video call.",
        flashlight: "Hardware torch requires the Vani Android APK Bridge.",
        battery: `Current device battery level is ${state.batteryPercent}.`,
        emergency_sos: "🚨 Emergency SOS alert activated.",
        focus_mode: "⏱️ 60-minute Focus Mode timer started.",
        set_reminder: "💊 Medicine reminder saved locally.",
        chat: `Received: "${rawText}". Install the Vani Android APK for full Gemini + device actions.`
      }
    };

    const reply = (replyMap[state.lang] || replyMap["en-IN"])[action] || replyMap["en-IN"].chat;
    return { action, target, message, reply };
  }

  function executeCommand(userText, explicitAction, explicitTarget) {
    const payload = buildCommandFromInput(userText, explicitAction, explicitTarget);
    if (els.userText) els.userText.textContent = userText;
    if (els.replyText) els.replyText.textContent = payload.reply;
    if (els.jsonPreview) els.jsonPreview.textContent = JSON.stringify(payload, null, 2);

    if (typeof window.AndroidBridge !== "undefined" && window.AndroidBridge?.executeAction) {
      window.AndroidBridge.executeAction(JSON.stringify(payload));
    } else {
      if (payload.action === "whatsapp_message") {
        const msg = payload.message || "Hello from Vani!";
        window.open(`https://api.whatsapp.com/send?text=${encodeURIComponent(msg)}`, "_blank", "noopener,noreferrer");
      } else if (payload.action === "emergency_sos" && els.sosBanner) {
        els.sosBanner.classList.remove("hidden");
      } else if (payload.action === "focus_mode") {
        startFocusTimer(60 * 60);
      } else if (payload.action === "set_reminder") {
        localStorage.setItem("vani_web_reminder", JSON.stringify({ name: payload.target, createdAt: Date.now() }));
      }
    }

    speakText(payload.reply);
  }

  function startFocusTimer(totalSeconds) {
    if (!els.focusBanner || !els.focusTimerText) return;
    clearInterval(state.focusInterval);
    state.focusSeconds = totalSeconds;
    els.focusBanner.classList.remove("hidden");
    const render = () => {
      const m = String(Math.floor(state.focusSeconds / 60)).padStart(2, "0");
      const s = String(state.focusSeconds % 60).padStart(2, "0");
      els.focusTimerText.textContent = `${m}:${s}`;
    };
    render();
    state.focusInterval = setInterval(() => {
      if (state.focusSeconds <= 1) {
        clearInterval(state.focusInterval);
        els.focusBanner.classList.add("hidden");
      } else {
        state.focusSeconds -= 1;
        render();
      }
    }, 1000);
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

  function initSpeechRecognition() {
    if (!els.micBtn) return;
    const SpeechRec = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SpeechRec) {
      els.micBtn.title = "Voice input works in Chrome/Android WebView. Use the text box below.";
      els.micBtn.addEventListener("click", () => {
        const s = STRINGS[state.lang] || STRINGS["en-IN"];
        executeCommand(s.defaultUser, "chat", "");
      });
      return;
    }

    els.micBtn.addEventListener("click", () => {
      const recognition = new SpeechRec();
      recognition.lang = state.lang;
      recognition.interimResults = false;
      recognition.maxAlternatives = 1;
      setOrbState("listening");

      recognition.onresult = (event) => {
        const transcript = event.results?.[0]?.[0]?.transcript || "";
        if (transcript.trim()) executeCommand(transcript.trim());
        else setOrbState("idle");
      };
      recognition.onerror = () => setOrbState("idle");
      recognition.onend = () => {
        if (els.orbShell?.classList.contains("is-listening")) setOrbState("idle");
      };
      recognition.start();
    });
  }

  function initCookieBanner() {
    if (!els.cookieBanner) return;
    const saved = localStorage.getItem("vani_cookie_consent");
    if (!saved) {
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

      const nameVal = (nameInput?.value || "").trim();
      if (nameVal.length < 2) {
        setErr(nameInput, "err-name", "Please enter at least 2 characters for your name.");
        valid = false;
      } else setErr(nameInput, "err-name", "");

      const emailVal = (emailInput?.value || "").trim();
      if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(emailVal)) {
        setErr(emailInput, "err-email", "Please enter a valid email address.");
        valid = false;
      } else setErr(emailInput, "err-email", "");

      const phoneVal = (phoneInput?.value || "").trim();
      const digits = phoneVal.replace(/\D/g, "");
      if (phoneVal && (digits.length < 7 || digits.length > 15)) {
        setErr(phoneInput, "err-phone", "Phone number must contain 7 to 15 digits.");
        valid = false;
      } else setErr(phoneInput, "err-phone", "");

      const msgVal = (msgInput?.value || "").trim();
      if (msgVal.length < 10) {
        setErr(msgInput, "err-message", "Please enter a message of at least 10 characters.");
        valid = false;
      } else setErr(msgInput, "err-message", "");

      if (valid && successBox) {
        successBox.classList.remove("hidden");
        els.contactForm.reset();
      }
    });
  }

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
  els.focusStopBtn?.addEventListener("click", () => {
    clearInterval(state.focusInterval);
    els.focusBanner?.classList.add("hidden");
  });

  initTelemetry();
  initSpeechRecognition();
  initCookieBanner();
  initContactFormValidation();
  renderUI();
})();
