function prayerRadians(v) { return v * Math.PI / 180; }
function prayerDegrees(v) { return v * 180 / Math.PI; }

function prayerJulianDay(date) {
    const y = date.getFullYear(), m = date.getMonth() + 1, d = date.getDate();
    const a = Math.floor((14 - m) / 12), yy = y + 4800 - a, mm = m + 12 * a - 3;
    return d + Math.floor((153 * mm + 2) / 5) + 365 * yy + Math.floor(yy / 4) - Math.floor(yy / 100) + Math.floor(yy / 400) - 32045;
}

function prayerSolar(jd) {
    const n = jd - 2451545.0008;
    const meanLongitude = (280.46 + 0.9856474 * n) % 360;
    const meanAnomaly = prayerRadians((357.528 + 0.9856003 * n) % 360);
    const eclipticLongitude = prayerRadians((meanLongitude + 1.915 * Math.sin(meanAnomaly) + 0.020 * Math.sin(2 * meanAnomaly)) % 360);
    const obliquity = prayerRadians(23.439 - 0.0000004 * n);
    const declination = Math.asin(Math.sin(obliquity) * Math.sin(eclipticLongitude));

    const l0 = prayerRadians((280.46646 + 0.98564736 * n) % 360);
    const omega = prayerRadians(125.04 - 1934.136 * (n / 36525));
    const eccentricity = 0.016708634 - 0.000042037 * (n / 36525);
    const y = Math.pow(Math.tan(obliquity / 2), 2);
    const equation = y * Math.sin(2 * l0)
        - 2 * eccentricity * Math.sin(meanAnomaly)
        + 4 * eccentricity * y * Math.sin(meanAnomaly) * Math.cos(2 * l0)
        - 0.5 * y * y * Math.sin(4 * l0)
        - 1.25 * eccentricity * eccentricity * Math.sin(2 * meanAnomaly);

    return { declination, equation: prayerDegrees(equation) * 4 };
}

function calculatePrayerTimes(date) {
    const lat = Number(state.settings.latitude), lng = Number(state.settings.longitude);
    if (!Number.isFinite(lat) || !Number.isFinite(lng)) return {};

    const methods = {
        makkah: [18.5, 18],
        egypt: [19.5, 17.5],
        karachi: [18, 18],
        "muslim-world": [18, 17],
        tehran: [17.7, 14]
    };
    const angles = state.settings.calculationMethod === "custom"
        ? [Number(state.settings.fajrAngle), Number(state.settings.ishaAngle)]
        : (methods[state.settings.calculationMethod] || methods.makkah);

    const solar = prayerSolar(prayerJulianDay(date));
    const latR = prayerRadians(lat);

    function hourAngleForAltitude(altitude) {
        const altitudeR = prayerRadians(altitude);
        const cosH = (Math.sin(altitudeR) - Math.sin(latR) * Math.sin(solar.declination)) /
            (Math.cos(latR) * Math.cos(solar.declination));
        if (cosH > 1) return 0;
        if (cosH < -1) return 180;
        return prayerDegrees(Math.acos(cosH));
    }

    // Browser offset is the local UTC offset for the selected date, including DST.
    const utcOffsetMinutes = -date.getTimezoneOffset();
    const noon = 720 - 4 * lng - solar.equation + utcOffsetMinutes;

    const fajr = noon - hourAngleForAltitude(-angles[0]) * 4;
    const dhuhr = noon;
    const asrShadow = 1 + Math.tan(Math.abs(latR - solar.declination));
    const asrAltitude = prayerDegrees(Math.atan(1 / asrShadow));
    const asr = noon + hourAngleForAltitude(asrAltitude) * 4;
    const maghrib = noon + hourAngleForAltitude(-0.833) * 4;
    const isha = noon + hourAngleForAltitude(-angles[1]) * 4;

    function formatMinute(minutes) {
        const normalized = ((Math.round(minutes) % 1440) + 1440) % 1440;
        return `${String(Math.floor(normalized / 60)).padStart(2, "0")}:${String(normalized % 60).padStart(2, "0")}`;
    }

    return {
        fajr: formatMinute(fajr),
        dhuhr: formatMinute(dhuhr),
        asr: formatMinute(asr),
        maghrib: formatMinute(maghrib),
        isha: formatMinute(isha)
    };
}

function getDisplayedPrayerTimes() {
    return state.settings.prayerMode === "auto"
        ? calculatePrayerTimes(getCurrentTaskDate())
        : (state.prayerTimes || {});
}

function getPrayerTaskId(prayerId) { return `prayer:${prayerId}`; }
function isPrayerDone(prayerId, date) { return isTaskDone(getPrayerTaskId(prayerId), date); }
function togglePrayerDone(prayerId, date) { return toggleTaskDone(getPrayerTaskId(prayerId), date); }