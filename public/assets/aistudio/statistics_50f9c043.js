function getWeeklyStats() {
    let total = 0, done = 0;
    DAYS.forEach(day => {
        const tasks = getTasksForDay(day.id);
        const date = getDateForDay(day.id);
        total += tasks.length;
        done += tasks.filter(task => isTaskDone(task.id, date)).length;
    });
    return { total, done, percent: total ? Math.round(done / total * 100) : 0 };
}

function renderStatistics() {
    const daily = getDayProgress(state.selectedDay);
    const weekly = getWeeklyStats();
    $("statsContent").innerHTML = `
        <h4>إحصائيات اليوم</h4><p>المهام المكتملة: ${daily.done}</p><p>إجمالي المهام: ${daily.total}</p><p>نسبة الإنجاز: ${daily.percent}%</p>
        <div class="divider"></div><h4>إحصائيات الأسبوع</h4><p>المهام المكتملة: ${weekly.done}</p><p>إجمالي المهام: ${weekly.total}</p><p>نسبة الإنجاز: ${weekly.percent}%</p>`;
}