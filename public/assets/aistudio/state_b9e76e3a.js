const DAYS = [
    { id: 0, name: "الأحد", short: "أحد" },
    { id: 1, name: "الاثنين", short: "إثن" },
    { id: 2, name: "الثلاثاء", short: "ثلا" },
    { id: 3, name: "الأربعاء", short: "أرب" },
    { id: 4, name: "الخميس", short: "خمي" },
    { id: 5, name: "الجمعة", short: "جمع" },
    { id: 6, name: "السبت", short: "سبت" }
];

const PRAYERS = [
    { id: "fajr", name: "الفجر" },
    { id: "dhuhr", name: "الظهر" },
    { id: "asr", name: "العصر" },
    { id: "maghrib", name: "المغرب" },
    { id: "isha", name: "العشاء" }
];

const DEFAULT_PRAYER_TIMES = {
    fajr: "05:00",
    dhuhr: "12:00",
    asr: "15:30",
    maghrib: "18:00",
    isha: "19:30"
};

function createInitialState() {
    return {
        version: 3,
        selectedDay: 0,
        viewWeekStart: "",
        weekSnapshots: {},
        tasks: [],
        records: {},
        prayerTimes: { ...DEFAULT_PRAYER_TIMES },
        settings: {
            theme: "light",
            accent: "#5368d8",
            weekStart: 0,
            timeFormat: "24",
            timelineStart: 4,
            timelineEnd: 24,
            hourWidth: 100,
            prayerMode: "auto",
            latitude: 24.7136,
            longitude: 46.6753,
            calculationMethod: "makkah",
            fajrAngle: 18.5,
            ishaAngle: 17,
            scheduleMode: "horizontal",
            timelineHeight: 310,
        }
    };
}
