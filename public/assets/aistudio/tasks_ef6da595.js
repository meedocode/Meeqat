function createUniqueTaskId() {
    if (globalThis.crypto && typeof globalThis.crypto.randomUUID === "function") {
        return globalThis.crypto.randomUUID();
    }
    return `task-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

function createTask(data) {
    return { id: createUniqueTaskId(), name: data.name, start: data.untimed ? "" : data.start, end: data.untimed ? "" : data.end, untimed: Boolean(data.untimed), order: Number(data.order || 0), days: [...data.days], color: data.color || state.settings.accent, note: data.note || "", prayerRelation: data.untimed ? "" : (data.prayerRelation || ""), relationOffset: Number(data.relationOffset || 0), createdAt: new Date().toISOString() };
}

function getTasksForDay(day) {
    const sourceTasks = isPastViewedWeek() ? getViewedTasks() : state.tasks;

    const regularTasks = sourceTasks
        .filter(task => task.days.includes(day))
        .map(task => {
            const copy = { ...task, isPrayer: false };
            if (copy.prayerRelation) {
                const [position, prayerId] = copy.prayerRelation.split(":");
                const oldSelected = state.selectedDay;
                state.selectedDay = day;
                const prayerTimes = getDisplayedPrayerTimes();
                state.selectedDay = oldSelected;
                const anchor = timeToMinutes(prayerTimes[prayerId]);
                if (Number.isFinite(anchor)) {
                    const duration = timeToMinutes(copy.end) - timeToMinutes(copy.start);
                    const offset = Number(copy.relationOffset || 0);
                    const linkedStart = position === "before" ? anchor - offset : anchor + offset;
                    copy.start = `${String(Math.floor(linkedStart / 60) % 24).padStart(2, "0")}:${String(linkedStart % 60).padStart(2, "0")}`;
                    copy.end = `${String(Math.floor((linkedStart + duration) / 60) % 24).padStart(2, "0")}:${String((linkedStart + duration) % 60).padStart(2, "0")}`;
                }
            }
            return copy;
        });

    if (typeof getDisplayedPrayerTimes !== "function") return regularTasks;

    const date = getDateForDay(day);
    const oldSelected = state.selectedDay;
    state.selectedDay = day;
    const prayerTimes = getDisplayedPrayerTimes();
    state.selectedDay = oldSelected;

    const prayerTasks = PRAYERS.map(prayer => {
        const start = prayerTimes[prayer.id];
        if (!start) return null;
        const startMinutes = timeToMinutes(start);
        let end = startMinutes + 30;
        if (prayer.id === "isha") end = Math.min(startMinutes + 30, 1439);
        const endTime = `${String(Math.floor(end / 60) % 24).padStart(2, "0")}:${String(end % 60).padStart(2, "0")}`;
        return {
            id: getPrayerTaskId(prayer.id),
            name: prayer.name,
            start,
            end: endTime,
            days: [day],
            color: "#15966b",
            note: "صلاة",
            isPrayer: true,
            prayerId: prayer.id
        };
    }).filter(Boolean);

    return [...regularTasks, ...prayerTasks]
        .sort((a, b) => timeToMinutes(a.start) - timeToMinutes(b.start));
}

function getTaskById(id) { return state.tasks.find(task => task.id === id); }

function saveTask(data) {
    const start = data.untimed ? 0 : timeToMinutes(data.start);
    const end = data.untimed ? 1 : timeToMinutes(data.end);
    const validTimes = data.untimed || (Number.isFinite(start) && Number.isFinite(end) && end > start);
    if (!data.name.trim() || !data.days.length || !validTimes) {
        alert("تحقق من اسم المهمة وأوقاتها وأيام التكرار.");
        return false;
    }
    if (data.id) {
        const task = getTaskById(data.id);
        if (!task) return false;
        Object.assign(task, { name: data.name.trim(), start: data.untimed ? "" : data.start, end: data.untimed ? "" : data.end, untimed: Boolean(data.untimed), order: Number(data.order || 0), days: [...data.days], color: data.color, note: data.note.trim(), prayerRelation: data.untimed ? "" : (data.prayerRelation || ""), relationOffset: Number(data.relationOffset || 0) });
    } else {
        state.tasks.push(createTask(data));
    }
    return saveState(state);
}

function deleteTask(id) {
    state.tasks = state.tasks.filter(task => task.id !== id);
    return saveState(state);
}

function isTaskDone(taskId, date) { return Boolean(state.records[getDateKey(date)]?.[taskId]); }

function toggleTaskDone(taskId, date) {
    const key = getDateKey(date);
    state.records[key] ||= {};
    state.records[key][taskId] = !state.records[key][taskId];
    return saveState(state);
}

function getDayProgress(day) {
    const date = getDateForDay(day);
    const tasks = getTasksForDay(day);
    const done = tasks.filter(task => isTaskDone(task.id, date)).length;
    return { total: tasks.length, done, percent: tasks.length ? Math.round(done / tasks.length * 100) : 0 };
}