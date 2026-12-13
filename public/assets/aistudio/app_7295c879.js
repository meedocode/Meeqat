/* Legacy section-based controller - retained only while migration is installed.
let state = loadState();
let editing = false;
let touchStartX = 0;
*/

let state = loadState();
let editing = false;
let touchStartX = 0;
let selectedDays = new Set();
let viewBaseDate = new Date();
const $ = id => document.getElementById(id);

/* NEW_CONTROLLER_MARKER */

function persist() { return saveState(state); }

function getOrderedDays() { return Array.from({ length: 7 }, (_, i) => (state.settings.weekStart + i) % 7); }

function render() {
    renderHeader(); renderDayStrip(); renderProgress();
    const mode = state.settings.scheduleMode || "horizontal";
    $("horizontalScheduleCard").hidden = mode !== "horizontal";
    $("verticalScheduleCard").hidden = mode !== "vertical";
    $("horizontalModeBtn").classList.toggle("active", mode === "horizontal");
    $("verticalModeBtn").classList.toggle("active", mode === "vertical");
    $("zoomOutBtn").hidden = mode !== "horizontal";
    $("zoomInBtn").hidden = mode !== "horizontal";
    $("zoomLabel").hidden = mode !== "horizontal";
    if (mode === "horizontal") renderTimeline(); else renderVerticalSchedule();
    renderMode();
}

function renderHeader() {
    const date = getCurrentTaskDate();
    $("dayTitle").textContent = DAYS[state.selectedDay].name;
    $("dateLabel").textContent = formatDate(date);
    $("weekLabel").textContent = getWeekLabel(date);
}

function renderDayStrip() {
    $("dayStrip").innerHTML = "";
    const todayKey = getDateKey(new Date());
    getOrderedDays().forEach(dayId => {
        const day = DAYS[dayId]; const date = getDateForDay(dayId);
        const button = document.createElement("button"); button.className = "day-tab";
        if (dayId === state.selectedDay) button.classList.add("active");
        if (getDateKey(date) === todayKey) button.classList.add("today");
        button.innerHTML = `<span class="day-short">${day.short}</span><span class="day-number">${new Intl.DateTimeFormat("ar", { day: "numeric" }).format(date)}</span>`;
        button.addEventListener("click", () => selectDay(dayId));
        $("dayStrip").appendChild(button);
    });
}

function renderProgress() {
    const progress = getDayProgress(state.selectedDay);
    $("progressText").textContent = `${progress.percent}%`;
    $("progressFill").style.width = `${progress.percent}%`;
    $("progressCaption").textContent = progress.total ? `أنجزت ${progress.done} من ${progress.total} مهام` : "أضف مهامك إلى هذا اليوم";
}

function renderMode() {
    $("modeHint").textContent = editing ? "اضغط على المهمة لتعديلها أو حذفها" : "اضغط على المهمة لتسجيل إنجازها";
    $("modeBtn").textContent = editing ? "إنهاء التعديل" : "تعديل الجدول";
    $("addTaskBtn").hidden = !editing;
    $("templateBtn").hidden = !editing || isPastViewedWeek();
}

function getTimelinePosition(time) {
    const start = state.settings.timelineStart * 60;
    const end = state.settings.timelineEnd * 60;
    return (timeToMinutes(time) - start) / (end - start) * 100;
}

function getTimelineWidth() {
    const scroll = $("timelineScroll");
    return scroll ? scroll.clientWidth : 1000;
}

function getHourWidth() {
    return state.settings.hourWidth || 100;
}

function getDefaultHourWidth() {
    const scroll = $("timelineScroll");
    const hours = state.settings.timelineEnd - state.settings.timelineStart;
    return scroll ? scroll.clientWidth / hours : 100;
}

function renderRuler() {
    const ruler = $("timelineRuler"); ruler.innerHTML = "";
    const start = state.settings.timelineStart; const end = state.settings.timelineEnd;
    $("timeline").querySelectorAll(".hour-line").forEach(line => line.remove());
    const hourWidth = getHourWidth();
    for (let hour = start; hour <= end; hour++) {
        const position = (hour - start) * hourWidth;
        const mark = document.createElement("span"); mark.className = "hour-mark"; mark.style.left = `${position}px`;
        mark.textContent = formatTime(`${String(hour % 24).padStart(2, "0")}:00`); ruler.appendChild(mark);
        if (hour < end) { const line = document.createElement("div"); line.className = "hour-line"; line.style.left = `${position}px`; $("timeline").appendChild(line); }
    }
}

function renderPrayers() {
    const layer = $("prayerLayer"); layer.innerHTML = "";
    const times = getDisplayedPrayerTimes();
    const start = state.settings.timelineStart * 60; const end = state.settings.timelineEnd * 60;
    const hourWidth = getHourWidth();
    PRAYERS.forEach(prayer => {
        const time = times?.[prayer.id]; if (!time) return;
        const minutes = timeToMinutes(time); if (minutes < start || minutes > end) return;
        const position = (minutes - start) / 60 * hourWidth;
        const marker = document.createElement("div"); marker.className = "prayer-marker"; marker.style.left = `${position}px`;
        const label = document.createElement("span"); label.className = "prayer-label"; label.style.left = `${position}px`; label.textContent = prayer.name;
        layer.append(marker, label);
    });
}

function getTaskLanes(tasks) {
    const lanes = []; return tasks.map(task => {
        const start = timeToMinutes(task.start); const end = timeToMinutes(task.end); let lane = 0;
        while (lanes[lane] !== undefined && lanes[lane] > start) lane++;
        lanes[lane] = end; return { task, lane };
    });
}

function makeTaskBlock(task, lane) {
    const block = document.createElement("div"); const date = getCurrentTaskDate();
    block.className = `task-block${isTaskDone(task.id, date) ? " done" : ""}`; block.style.background = task.color;
    const start = timeToMinutes(task.start); const end = timeToMinutes(task.end);
    const timelineStart = state.settings.timelineStart * 60; const timelineEnd = state.settings.timelineEnd * 60;
    const visibleStart = Math.max(start, timelineStart); const visibleEnd = Math.min(end, timelineEnd);
    const hourWidth = getHourWidth();
    block.style.left = `${(visibleStart - timelineStart) / 60 * hourWidth}px`; block.style.width = `${(visibleEnd - visibleStart) / 60 * hourWidth}px`; block.style.top = `${lane * 76 + 8}px`;
    const name = document.createElement("span"); name.className = "task-block-name"; name.textContent = task.name;
    block.append(name);
    if (editing && isViewedWeekEditable()) {
        const actions = document.createElement("div"); actions.className = "task-block-actions";
        const edit = document.createElement("button"); edit.textContent = "✎"; edit.type = "button"; edit.addEventListener("click", event => { event.stopPropagation(); openTaskDialog(task); });
        const remove = document.createElement("button"); remove.textContent = "×"; remove.type = "button"; remove.addEventListener("click", event => { event.stopPropagation(); if (confirm(`حذف مهمة "${task.name}" من جميع أيام تكرارها؟`)) { deleteTask(task.id); render(); } });
        actions.append(edit, remove); block.appendChild(actions);
    }
    block.addEventListener("click", () => { if (editing) openTaskDialog(task); else { toggleTaskDone(task.id, date); render(); } });
    enableTaskDragging(block, task);
    return block;
}

function renderCurrentTime() {
    const line = $("currentTimeLine"); const now = new Date(); const minutes = now.getHours() * 60 + now.getMinutes();
    const start = state.settings.timelineStart * 60; const end = state.settings.timelineEnd * 60;
    const isToday = getDateKey(getCurrentTaskDate()) === getDateKey(now);
    if (!isToday || minutes < start || minutes > end) { line.style.display = "none"; return; }
    const hourWidth = getHourWidth();
    line.style.display = "block"; line.style.left = `${(minutes - start) / 60 * hourWidth}px`;
}

function renderTimeline() {
    const timeline = $("timeline");
    const hours = state.settings.timelineEnd - state.settings.timelineStart;
    const width = getHourWidth() * hours;
    timeline.style.width = `${width}px`;
    $("timelineRuler").style.width = `${width}px`;
    $("taskLayer").style.width = `${width}px`;
    timeline.style.minHeight = `${state.settings.timelineHeight || 310}px`;
    renderRuler(); renderPrayers();
    const taskLayer = $("taskLayer"); taskLayer.innerHTML = "";
    const tasks = getTasksForDay(state.selectedDay).filter(task => timeToMinutes(task.start) < state.settings.timelineEnd * 60 && timeToMinutes(task.end) > state.settings.timelineStart * 60);
    const positioned = getTaskLanes(tasks); positioned.forEach(({ task, lane }) => taskLayer.appendChild(makeTaskBlock(task, lane)));
    const lanes = positioned.length ? Math.max(...positioned.map(item => item.lane)) + 1 : 0;
    taskLayer.style.minHeight = `${Math.max(250, lanes * 76 + 20)}px`; renderCurrentTime();
}

function selectDay(day) { state.selectedDay = day; persist(); render(); }
function moveDay(direction) { const days = getOrderedDays(); const index = days.indexOf(state.selectedDay); selectDay(days[(index + direction + 7) % 7]); }

function renderWeekdayPicker(days = []) {
    selectedDays = new Set(days); const container = $("weekdayPicker"); container.innerHTML = "";
    getOrderedDays().forEach(dayId => {
        const button = document.createElement("button"); button.type = "button"; button.className = "weekday-option"; button.textContent = DAYS[dayId].short;
        if (selectedDays.has(dayId)) button.classList.add("selected");
        button.addEventListener("click", () => { if (selectedDays.has(dayId)) { selectedDays.delete(dayId); button.classList.remove("selected"); } else { selectedDays.add(dayId); button.classList.add("selected"); } });
        container.appendChild(button);
    });
}

function openTaskDialog(task = null) {
    if (!isViewedWeekEditable()) { alert("الأسبوع السابق محفوظ ولا يمكن تعديله."); return; }
    $("taskDialogTitle").textContent = task ? "تعديل مهمة" : "إضافة مهمة";
    $("taskId").value = task?.id || ""; $("taskName").value = task?.name || ""; $("taskStart").value = task?.start || "08:00"; $("taskEnd").value = task?.end || "15:00"; $("taskColor").value = task?.color || state.settings.accent; $("taskNote").value = task?.note || "";
    $("taskPrayerPeriod").value = "";
    $("taskPrayerPeriod").onchange = () => {
        const times = getDisplayedPrayerTimes(); const period = $("taskPrayerPeriod").value;
        const map = { "fajr-dhuhr": ["fajr", "dhuhr"], "dhuhr-asr": ["dhuhr", "asr"], "asr-maghrib": ["asr", "maghrib"], "maghrib-isha": ["maghrib", "isha"] };
        if (period === "isha-nextfajr") { $("taskStart").value = times.isha || "19:30"; $("taskEnd").value = "23:59"; }
        else if (map[period]) { $("taskStart").value = times[map[period][0]] || "08:00"; $("taskEnd").value = times[map[period][1]] || "15:00"; }
    };
    $("taskPrayerRelation").value = task?.prayerRelation || "";
    $("taskRelationOffset").value = task?.relationOffset ?? 15;
    $("taskUntimed").checked = Boolean(task?.untimed);
    $("taskOrder").value = task?.order ?? 0;
    $("taskTimeFields").hidden = Boolean(task?.untimed);
    $("taskUntimed").onchange = () => { $("taskTimeFields").hidden = $("taskUntimed").checked; };
    renderWeekdayPicker(task?.days || [state.selectedDay]); $("taskDialog").showModal();
}

function submitTask(event) {
    event.preventDefault();
    const data = { id: $("taskId").value || null, name: $("taskName").value, start: $("taskStart").value, end: $("taskEnd").value, untimed: $("taskUntimed").checked, order: $("taskOrder").value, days: [...selectedDays], color: $("taskColor").value, note: $("taskNote").value, prayerRelation: $("taskPrayerRelation").value, relationOffset: $("taskRelationOffset").value };
    if (saveTask(data)) { $("taskDialog").close(); render(); }
}

function renderManageTasks() {
    const container = $("manageContent"); container.innerHTML = "";
    if (!state.tasks.length) { container.textContent = "لا توجد مهام مسجلة."; return; }
    state.tasks.forEach(task => {
        const row = document.createElement("div"); row.className = "manage-task";
        const color = document.createElement("span"); color.className = "manage-task-color"; color.style.background = task.color;
        const main = document.createElement("div"); main.className = "manage-task-main";
        const name = document.createElement("strong"); name.textContent = task.name;
        const details = document.createElement("small"); details.textContent = `${task.start} – ${task.end} · ` + task.days.map(id => DAYS[id].short).join("، "); main.append(name, details);
        const edit = document.createElement("button"); edit.textContent = "✎"; edit.addEventListener("click", () => { $("manageDialog").close(); openTaskDialog(task); });
        const remove = document.createElement("button"); remove.textContent = "×"; remove.addEventListener("click", () => { if (confirm(`حذف "${task.name}"؟`)) { deleteTask(task.id); render(); renderManageTasks(); } });
        row.append(color, main, edit, remove); container.appendChild(row);
    });
}

function bindEvents() {
    $("prevWeekBtn").addEventListener("click", () => moveViewedWeek(-1));
    $("nextWeekBtn").addEventListener("click", () => moveViewedWeek(1));
    $("todayWeekBtn").addEventListener("click", goToCurrentWeek);
    $("modeBtn").addEventListener("click", () => {
        if (!isViewedWeekEditable()) { alert("الأسبوع السابق محفوظ ولا يمكن تعديله."); return; }
        editing = !editing; render();
    });
    $("addTaskBtn").addEventListener("click", () => { if (isViewedWeekEditable()) openTaskDialog(); else alert("الأسبوع السابق محفوظ ولا يمكن تعديله."); });
    $("templateBtn").addEventListener("click", () => { renderManageTasks(); $("manageDialog").showModal(); });
    $("taskForm").addEventListener("submit", submitTask);
    $("cancelTask").addEventListener("click", () => $("taskDialog").close());
    $("settingsBtn").addEventListener("click", () => { renderSettings(); $("settingsDialog").showModal(); });
    $("statsBtn").addEventListener("click", () => { renderStatistics(); $("statsDialog").showModal(); });
    document.querySelectorAll(".close-dialog").forEach(button => button.addEventListener("click", () => button.closest("dialog").close()));
    $("dayStrip").addEventListener("touchstart", event => { touchStartX = event.changedTouches[0].screenX; }, { passive: true });
    $("dayStrip").addEventListener("touchend", event => { const delta = event.changedTouches[0].screenX - touchStartX; if (Math.abs(delta) > 60) moveDay(delta < 0 ? 1 : -1); }, { passive: true });
    $("timelineScroll").addEventListener("touchstart", event => { touchStartX = event.changedTouches[0].screenX; }, { passive: true });
    document.addEventListener("keydown", event => { if (event.target.matches("input, textarea, select") || event.target.closest("dialog")) return; if (event.key === "ArrowLeft") moveDay(1); if (event.key === "ArrowRight") moveDay(-1); });
    $("zoomInBtn").addEventListener("click", () => setTimelineZoom(state.settings.hourWidth + 20));
    $("zoomOutBtn").addEventListener("click", () => setTimelineZoom(state.settings.hourWidth - 20));
    $("horizontalModeBtn").addEventListener("click", () => setScheduleMode("horizontal"));
    $("verticalModeBtn").addEventListener("click", () => setScheduleMode("vertical"));
}

function minutesToTime(minutes) {
    const normalized = ((Math.round(minutes / 15) * 15) + 1440) % 1440;
    return `${String(Math.floor(normalized / 60)).padStart(2, "0")}:${String(normalized % 60).padStart(2, "0")}`;
}

function enableTaskDragging(block, task) {
    if (!editing || task.isPrayer || !isViewedWeekEditable()) return;
    block.classList.add("editing"); block.style.touchAction = "none";

    const leftHandle = document.createElement("span"); leftHandle.className = "resize-handle left";
    const rightHandle = document.createElement("span"); rightHandle.className = "resize-handle right";
    block.append(leftHandle, rightHandle);

    let drag = null;

    block.addEventListener("pointerdown", event => {
        if (event.target.closest("button")) return;
        event.preventDefault(); event.stopPropagation();
        const mode = event.target === leftHandle ? "left" : event.target === rightHandle ? "right" : "move";
        drag = {
            mode,
            pointerId: event.pointerId,
            x: event.clientX,
            start: timeToMinutes(task.start),
            end: timeToMinutes(task.end),
            moved: false
        };
        block.setPointerCapture?.(event.pointerId);
        block.classList.add("dragging");
    });

    block.addEventListener("pointermove", event => {
        if (!drag) return;
        const delta = Math.round((event.clientX - drag.x) / getHourWidth() * 60 / 15) * 15;
        if (delta === 0) return;

        drag.moved = true;
        const timelineStart = state.settings.timelineStart * 60;
        const timelineEnd = state.settings.timelineEnd * 60;
        let start = drag.start;
        let end = drag.end;

        if (drag.mode === "move") {
            const duration = drag.end - drag.start;
            start = Math.max(timelineStart, Math.min(timelineEnd - duration, drag.start + delta));
            end = start + duration;
        } else if (drag.mode === "left") {
            start = Math.max(timelineStart, Math.min(drag.end - 15, drag.start + delta));
        } else {
            end = Math.min(timelineEnd, Math.max(drag.start + 15, drag.end + delta));
        }

        block.style.left = `${(start - timelineStart) / 60 * getHourWidth()}px`;
        const liveWidth = (end - start) / 60 * getHourWidth();
        block.style.width = `${liveWidth}px`;
        block.classList.remove("compact-task");

        drag.previewStart = start;
        drag.previewEnd = end;
    });

    block.addEventListener("pointerup", event => {
        if (!drag) return;
        block.releasePointerCapture?.(event.pointerId);
        block.classList.remove("dragging");

        if (drag.moved && drag.previewStart !== undefined) {
            const realTask = getTaskById(task.id);
            if (realTask) {
                realTask.start = minutesToTime(drag.previewStart);
                realTask.end = minutesToTime(drag.previewEnd);
                realTask.prayerRelation = "";
                realTask.relationOffset = 0;
                saveState(state);
            }
            render();
        }
        drag = null;
    });

    block.addEventListener("pointercancel", () => { drag = null; block.classList.remove("dragging"); });
}

function restoreViewedWeek() {
    if (state.viewWeekStart) {
        const [year, month, day] = state.viewWeekStart.split("-").map(Number);
        viewBaseDate = new Date(year, month - 1, day);
        viewBaseDate.setHours(0, 0, 0, 0);
    } else {
        viewBaseDate = new Date();
        state.viewWeekStart = getWeekSnapshotKey(viewBaseDate);
    }
}

function moveViewedWeek(offset) {
    const start = getWeekStart(viewBaseDate);
    start.setDate(start.getDate() + offset * 7);
    viewBaseDate = start;
    state.viewWeekStart = getWeekSnapshotKey(viewBaseDate);
    editing = false;
    persist();
    render();
}

function goToCurrentWeek() {
    viewBaseDate = new Date();
    state.viewWeekStart = getWeekSnapshotKey(viewBaseDate);
    editing = false;
    persist();
    render();
}

function isViewedWeekEditable() { return !isPastViewedWeek(); }

function setTimelineZoom(hourWidth) {
    const minHourWidth = getDefaultHourWidth();
    state.settings.hourWidth = Math.max(minHourWidth, Math.min(180, hourWidth));
    persist();
    $("zoomLabel").textContent = `${Math.round(state.settings.hourWidth)}%`;
    renderTimeline();
}

function renderVerticalSchedule() {
    const list = $("verticalTaskList");
    if (!list) return;
    list.innerHTML = "";

    const date = getCurrentTaskDate();
    const tasks = getTasksForDay(state.selectedDay)
        .slice()
        .sort((a, b) => {
            const aStart = timeToMinutes(a.start);
            const bStart = timeToMinutes(b.start);
            if (Number.isFinite(aStart) && Number.isFinite(bStart) && aStart !== bStart) return aStart - bStart;
            return (a.order ?? 0) - (b.order ?? 0);
        });

    if (!tasks.length) {
        const empty = document.createElement("p");
        empty.className = "vertical-empty";
        empty.textContent = "لا توجد مهام لهذا اليوم";
        list.appendChild(empty);
        return;
    }

    tasks.forEach(task => {
        const row = document.createElement("button");
        row.type = "button";
        row.className = `vertical-task-row${isTaskDone(task.id, date) ? " done" : ""}`;
        row.style.setProperty("--task-color", task.color || state.settings.accent);

        const check = document.createElement("span");
        check.className = "vertical-task-check";
        check.textContent = isTaskDone(task.id, date) ? "✓" : "";

        const main = document.createElement("span");
        main.className = "vertical-task-main";

        const name = document.createElement("strong");
        name.textContent = task.name;

        const time = document.createElement("small");
        time.textContent = task.untimed ? "بدون وقت" : (task.isPrayer ? formatTime(task.start) : `${formatTime(task.start)} – ${formatTime(task.end)}`);

        main.append(name, time);
        row.append(check, main);

        row.addEventListener("click", () => {
            if (editing && isViewedWeekEditable() && !task.isPrayer) openTaskDialog(task);
            else toggleTaskDone(task.id, date);
            render();
        });

        list.appendChild(row);
    });
}

function setScheduleMode(mode) {
    state.settings.scheduleMode = mode === "vertical" ? "vertical" : "horizontal";
    persist();
    $("horizontalModeBtn").classList.toggle("active", mode === "horizontal");
    $("verticalModeBtn").classList.toggle("active", mode === "vertical");
    $("horizontalScheduleCard").hidden = mode !== "horizontal";
    $("verticalScheduleCard").hidden = mode !== "vertical";
    $("zoomOutBtn").hidden = mode !== "horizontal";
    $("zoomInBtn").hidden = mode !== "horizontal";
    $("zoomLabel").hidden = mode !== "horizontal";
    render();
}

function init() {
    restoreViewedWeek();
    ensureCurrentWeekSnapshot();
    applySettings();
    bindSettings();
    bindEvents();
    if (!state.settings.hourWidth || state.settings.hourWidth < getDefaultHourWidth()) {
        state.settings.hourWidth = getDefaultHourWidth();
    }
    $("zoomLabel").textContent = `${Math.round(state.settings.hourWidth)}%`;
    renderSettings();
    render();
}

document.addEventListener("DOMContentLoaded", init);
window.addEventListener("resize", () => { if ((state.settings.scheduleMode || "horizontal") === "horizontal") renderTimeline(); });
