function applySettings() {
    document.documentElement.dataset.theme = state.settings.theme === "system" ? (matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light") : state.settings.theme;
    document.documentElement.style.setProperty("--primary", state.settings.accent);
}

function renderSettings() {
    $("themeSetting").value = state.settings.theme;
    $("accentSetting").value = state.settings.accent;
    $("weekStartSetting").value = state.settings.weekStart;
    $("timeFormatSetting").value = state.settings.timeFormat;
    const container = $("prayerSettings");
    container.innerHTML = "";
    const grid = document.createElement("div"); grid.className = "prayer-times-grid";
    PRAYERS.forEach(prayer => {
        const wrapper = document.createElement("div"); wrapper.className = "prayer-time-field";
        const label = document.createElement("label"); label.textContent = prayer.name;
        const input = document.createElement("input"); input.type = "time";
        input.value = state.prayerTimes[prayer.id] || "";
        input.addEventListener("change", () => { state.prayerTimes[prayer.id] = input.value; persist(); renderTimeline(); });
        wrapper.append(label, input); grid.appendChild(wrapper);
    });
    container.appendChild(grid);
    bindPrayerSettings();
}

function bindSettings() {
    $("themeSetting").addEventListener("change", event => { state.settings.theme = event.target.value; applySettings(); persist(); });
    $("accentSetting").addEventListener("input", event => { state.settings.accent = event.target.value; applySettings(); persist(); });
    $("weekStartSetting").addEventListener("change", event => { state.settings.weekStart = Number(event.target.value); persist(); render(); });
    $("timeFormatSetting").addEventListener("change", event => { state.settings.timeFormat = event.target.value; persist(); render(); });
    $("exportBtn").addEventListener("click", () => exportState(state));
    $("importBtn").addEventListener("click", () => {
        if (window.MeeqatBridge?.openImportPicker) {
            window.__nativeImportCallback = data => {
                const initial = createInitialState();
                state = { ...initial, ...data, settings: { ...initial.settings, ...data.settings }, prayerTimes: { ...initial.prayerTimes, ...data.prayerTimes }, weekSnapshots: data.weekSnapshots || {} };
                persist(); applySettings(); restoreViewedWeek(); render(); renderSettings(); $("settingsDialog").close(); alert("تم استيراد النسخة الاحتياطية.");
            };
            window.MeeqatBridge.openImportPicker();
        } else {
            $("importFile").click();
        }
    });
    $("importFile").addEventListener("change", event => {
        const file = event.target.files[0]; if (!file) return;
        importState(file, data => {
            const initial = createInitialState();
            state = { ...initial, ...data, settings: { ...initial.settings, ...data.settings }, prayerTimes: { ...initial.prayerTimes, ...data.prayerTimes } };
            persist(); applySettings(); render(); renderSettings(); $("settingsDialog").close(); alert("تم استيراد النسخة الاحتياطية.");
        }); event.target.value = "";
    });
    $("resetBtn").addEventListener("click", () => {
        if (!confirm("سيتم حذف جميع المهام والسجلات والإعدادات. هل أنت متأكد؟") || !confirm("تأكيد أخير: لا يمكن التراجع عن هذه العملية.")) return;
        state = createInitialState(); persist(); applySettings(); render(); renderSettings();
    });
}

function bindPrayerSettings() {
    $("prayerModeSetting").value = state.settings.prayerMode;
    $("latitudeSetting").value = state.settings.latitude ?? 24.7136;
    $("longitudeSetting").value = state.settings.longitude ?? 46.6753;
    $("calculationMethodSetting").value = state.settings.calculationMethod;
    $("prayerAutoSettings").hidden = state.settings.prayerMode !== "auto";
    $("prayerManualSettings").hidden = state.settings.prayerMode !== "manual";

    $("prayerModeSetting").onchange = event => { state.settings.prayerMode = event.target.value; persist(); renderSettings(); renderTimeline(); };
    $("latitudeSetting").onchange = event => { state.settings.latitude = Number(event.target.value); persist(); renderTimeline(); };
    $("longitudeSetting").onchange = event => { state.settings.longitude = Number(event.target.value); persist(); renderTimeline(); };
    $("calculationMethodSetting").onchange = event => { state.settings.calculationMethod = event.target.value; persist(); renderTimeline(); };
    $("locateBtn").onclick = () => {
        if (!navigator.geolocation) return alert("تحديد الموقع غير مدعوم في هذا المتصفح.");
        navigator.geolocation.getCurrentPosition(position => {
            state.settings.latitude = position.coords.latitude;
            state.settings.longitude = position.coords.longitude;
            persist(); renderSettings(); renderTimeline();
        }, () => alert("تعذر تحديد موقعك."), { enableHighAccuracy: true, timeout: 10000 });
    };
    const heightSetting = $("timelineHeightSetting");
    if (heightSetting) {
        heightSetting.value = state.settings.timelineHeight || 310;
        heightSetting.oninput = event => {
            state.settings.timelineHeight = Number(event.target.value);
            persist();
            if ($("timeline")) $("timeline").style.minHeight = `${state.settings.timelineHeight}px`;
        };
    }
}