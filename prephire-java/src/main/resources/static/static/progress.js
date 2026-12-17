const fullDate = new Intl.DateTimeFormat(undefined, {dateStyle: "medium", timeStyle: "short"});
const shortDate = new Intl.DateTimeFormat(undefined, {day: "numeric", month: "short"});
for (const time of document.querySelectorAll("time")) {
    const completed = new Date(time.dateTime);
    if (Number.isNaN(completed.valueOf())) continue;
    if (time.classList.contains("short-date")) {
        time.textContent = shortDate.format(completed);
        const link = time.closest("a");
        const score = link.querySelector("strong").textContent;
        link.title += " · " + fullDate.format(completed) + " · " + score + "/100";
        link.setAttribute("aria-label", "Open report for " + link.title);
    } else {
        time.textContent = fullDate.format(completed);
    }
}
for (const plot of document.querySelectorAll(".plot-scroll")) {
    const showLatest = new ResizeObserver(() => {
        plot.scrollLeft = plot.scrollWidth;
    });
    showLatest.observe(plot);
}
