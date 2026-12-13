function getWeekStart(date = (typeof viewBaseDate !== "undefined" ? viewBaseDate : new Date())) {
    const result = new Date(date);
    result.setHours(0, 0, 0, 0);
    const start = state.settings.weekStart;
    const difference = (result.getDay() - start + 7) % 7;
    result.setDate(result.getDate() - difference);
    return result;
}

function getDateForDay(dayIndex, baseDate = (typeof viewBaseDate !== "undefined" ? viewBaseDate : new Date())) {
    const date = getWeekStart(baseDate);
    const offset = (dayIndex - state.settings.weekStart + 7) % 7;
    date.setDate(date.getDate() + offset);
    return date;
}

function getDateKey(date) {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}-${month}-${day}`;
}

function getDayIndex(date) { return date.getDay(); }

function formatDate(date) {
    return new Intl.DateTimeFormat("ar", { day: "numeric", month: "long", year: "numeric" }).format(date);
}

function getWeekLabel(date = new Date()) {
    const start = getWeekStart(date);
    const end = new Date(start);
    end.setDate(end.getDate() + 6);
    const format = new Intl.DateTimeFormat("ar", { day: "numeric", month: "short" });
    return `الأسبوع ${format.format(start)} – ${format.format(end)}`;
}

function timeToMinutes(time) {
    if (!/^\d{2}:\d{2}$/.test(time || "")) return NaN;
    const [hours, minutes] = time.split(":").map(Number);
    if (hours > 23 || minutes > 59) return NaN;
    return hours * 60 + minutes;
}

function formatTime(time) {
    if (state.settings.timeFormat === "24") return time;
    const [hours, minutes] = time.split(":").map(Number);
    const suffix = hours >= 12 ? "م" : "ص";
    return `${hours % 12 || 12}:${String(minutes).padStart(2, "0")} ${suffix}`;
}

function getCurrentTaskDate() { return getDateForDay(state.selectedDay); }

function getWeekSnapshotKey(date = viewBaseDate) {
    return getDateKey(getWeekStart(date));
}

function isPastViewedWeek() {
    const viewed = getWeekSnapshotKey(viewBaseDate);
    const current = getWeekSnapshotKey(new Date());
    return viewed < current;
}

function isFutureViewedWeek() {
    const viewed = getWeekSnapshotKey(viewBaseDate);
    const current = getWeekSnapshotKey(new Date());
    return viewed > current;
}

function ensureCurrentWeekSnapshot() {
    const key = getWeekSnapshotKey(viewBaseDate);
    if (isPastViewedWeek() && !state.weekSnapshots[key]) {
        const snapshotTasks = state.tasks.map(task => ({
            ...task,
            days: [...task.days]
        })).filter(task => task.days.length);
        state.weekSnapshots[key] = {
            createdAt: new Date().toISOString(),
            tasks: snapshotTasks,
            prayerTimes: JSON.parse(JSON.stringify(state.prayerTimes)),
            settings: JSON.parse(JSON.stringify(state.settings))
        };
        saveState(state);
    }
}

function getViewedTasks() {
    ensureCurrentWeekSnapshot();
    const key = getWeekSnapshotKey(viewBaseDate);
    if (isPastViewedWeek() && state.weekSnapshots[key]) {
        return state.weekSnapshots[key].tasks;
    }
    return state.tasks;
}
