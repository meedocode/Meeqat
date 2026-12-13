const STORAGE_KEY = "weekly-grid-data-v2";

function loadState() {
    try {
        const saved = localStorage.getItem(STORAGE_KEY);
        if (!saved) return createInitialState();

        const data = JSON.parse(saved);
        const initial = createInitialState();

        return {
            ...initial,
            ...data,
            settings: { ...initial.settings, ...data.settings },
            prayerTimes: data.prayerTimes && typeof data.prayerTimes.fajr === "string"
                ? { ...initial.prayerTimes, ...data.prayerTimes }
                : { ...DEFAULT_PRAYER_TIMES, ...(data.prayerTimes?.[0] || {}) },
            records: data.records || {},
            weekSnapshots: data.weekSnapshots && typeof data.weekSnapshots === "object" ? data.weekSnapshots : {},
            tasks: Array.isArray(data.tasks) ? data.tasks : []
        };
    } catch (error) {
        console.error("Loading error:", error);
        return createInitialState();
    }
}

function saveState(state) {
    try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
        return true;
    } catch (error) {
        alert("تعذر حفظ البيانات. قد تكون مساحة التخزين ممتلئة.");
        return false;
    }
}

function exportState(state) {
    if (window.MeeqatBridge && typeof window.MeeqatBridge.exportBackup === "function") {
        window.MeeqatBridge.exportBackup(JSON.stringify(state, null, 2));
        return;
    }

    const file = new Blob([JSON.stringify(state, null, 2)], { type: "application/json" });
    const url = URL.createObjectURL(file);
    const link = document.createElement("a");
    link.href = url;
    link.download = `weekly-grid-${new Date().toISOString().slice(0, 10)}.json`;
    link.click();
    URL.revokeObjectURL(url);
}

function importState(file, callback) {
    const reader = new FileReader();
    reader.onload = () => {
        try {
            const data = JSON.parse(reader.result);
            if (!data || !Array.isArray(data.tasks) || !data.settings || typeof data.records !== "object") {
                throw new Error("Invalid backup");
            }
            callback(data);
        } catch (error) {
            alert("الملف غير صالح أو لا يحتوي على نسخة احتياطية صحيحة.");
        }
    };
    reader.readAsText(file);
}

window.__receiveNativeBackup = json => {
    if (!window.__nativeImportCallback) return;
    try {
        const data = JSON.parse(json);
        if (!data || !Array.isArray(data.tasks) || !data.settings || typeof data.records !== "object") throw new Error("Invalid backup");
        window.__nativeImportCallback(data);
        window.__nativeImportCallback = null;
    } catch (error) {
        alert("الملف غير صالح أو لا يحتوي على نسخة احتياطية صحيحة.");
    }
};
