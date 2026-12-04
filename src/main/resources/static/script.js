const form = document.getElementById("matchForm");
const resumeInput = document.getElementById("resume");
const jobInput = document.getElementById("job");
const formError = document.getElementById("formError");

const resultsSection = document.getElementById("results");
const scoreCircle = document.getElementById("scoreCircle");
const matchPercentSpan = document.getElementById("matchPercent");
const scoreMessage = document.getElementById("scoreMessage");

const listBoth = document.getElementById("skillsBoth");
const listMissing = document.getElementById("skillsMissing");
const listExtra = document.getElementById("skillsExtra");
const copyMissingBtn = document.getElementById("copyMissingBtn");
const breakdown = document.getElementById("breakdown");
const fileInput = document.getElementById("fileInput");

const submitBtn = document.getElementById("submitBtn");
const btnText = document.getElementById("btnText");
const btnSpinner = document.getElementById("btnSpinner");

const EXAMPLE_RESUME = `Computer Science student. Built a REST API with Java and Spring Boot backed by PostgreSQL.
Front end in React and TypeScript. Version control with Git and GitHub; ran unit tests with JUnit.
Deployed a side project with Docker. Comfortable on Linux. Strong teamwork and communication.`;

const EXAMPLE_JOB = `Junior Backend Engineer

Requirements
- Java and Spring Boot
- SQL and REST APIs
- Git, and clear communication

Nice to have
- Docker, Kubernetes, AWS
- CI/CD pipelines, Kafka
- Experience in an Agile team`;

let lastMissing = [];

form.addEventListener("submit", (e) => {
    e.preventDefault();
    analyze();
});

// Ctrl+Enter / Cmd+Enter submits from either text box.
form.addEventListener("keydown", (e) => {
    if (e.key === "Enter" && (e.ctrlKey || e.metaKey)) {
        e.preventDefault();
        analyze();
    }
});

document.getElementById("exampleBtn").addEventListener("click", () => {
    resumeInput.value = EXAMPLE_RESUME;
    jobInput.value = EXAMPLE_JOB;
    analyze();
});

document.getElementById("clearBtn").addEventListener("click", () => {
    resumeInput.value = "";
    jobInput.value = "";
    setFieldStatus("resume", "");
    setFieldStatus("job", "");
    showError("");
    resultsSection.classList.add("hidden");
    resumeInput.focus();
});

copyMissingBtn.addEventListener("click", async () => {
    try {
        await navigator.clipboard.writeText(lastMissing.join(", "));
        flashLabel(copyMissingBtn, "Copied!");
    } catch {
        flashLabel(copyMissingBtn, "Copy failed");
    }
});

async function analyze() {
    const resumeText = resumeInput.value;
    const jobText = jobInput.value;

    if (!resumeText.trim() || !jobText.trim()) {
        showError("Please paste both your resume and the job description.");
        (resumeText.trim() ? jobInput : resumeInput).focus();
        return;
    }
    if (submitBtn.disabled) return;

    showError("");
    setLoading(true);

    try {
        // Relative URL: works on whatever host and port the app is served from.
        const response = await fetch("/api/match", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ resumeText, jobText }),
        });

        const data = await response.json().catch(() => ({}));
        if (!response.ok) {
            throw new Error(data.error || `Server error (${response.status}).`);
        }
        displayResults(data);
    } catch (err) {
        console.error(err);
        showError(
            err instanceof TypeError
                ? "Could not reach the server. Is the backend running?"
                : err.message
        );
    } finally {
        setLoading(false);
    }
}

function showError(message) {
    formError.textContent = message;
    formError.classList.toggle("hidden", !message);
}

function setLoading(isLoading) {
    submitBtn.disabled = isLoading;
    btnText.textContent = isLoading ? "Analyzing…" : "Analyze Match";
    btnSpinner.classList.toggle("hidden", !isLoading);
}

function displayResults(data) {
    const score = Number(data.matchPercent) || 0;

    const niceToHave = new Set(data.niceToHave || []);
    const coveredBy = data.coveredBy || {};
    // Required missing skills first: they matter most.
    const missing = [...(data.skillsMissing || [])].sort(
        (a, b) => niceToHave.has(a) - niceToHave.has(b)
    );

    renderList(listBoth, data.skillsInBoth, (skill) =>
        coveredBy[skill] ? { note: `via ${coveredBy[skill]}`, title: `Counted because your resume lists ${coveredBy[skill]}` } : {}
    );
    renderList(listMissing, missing, (skill) =>
        niceToHave.has(skill) ? { note: "nice to have", className: "optional" } : {}
    );
    renderList(listExtra, data.skillsExtra);
    renderBreakdown(data.required, data.optional);

    lastMissing = missing;
    copyMissingBtn.classList.toggle("hidden", lastMissing.length === 0);

    scoreMessage.textContent = buildScoreMessage(score, data);
    scoreCircle.style.setProperty("--score-color", scoreColor(score));

    resultsSection.classList.remove("hidden");
    animateScore(score);
    resultsSection.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

function renderList(ul, items, decorate = () => ({})) {
    ul.innerHTML = "";
    if (!items || items.length === 0) {
        const li = document.createElement("li");
        li.className = "empty";
        li.textContent = "None";
        ul.appendChild(li);
        return;
    }
    for (const skill of items) {
        const { note, className, title } = decorate(skill);
        const li = document.createElement("li");
        li.textContent = skill;
        if (note) {
            const small = document.createElement("small");
            small.textContent = note;
            li.appendChild(small);
        }
        if (className) li.className = className;
        if (title) li.title = title;
        ul.appendChild(li);
    }
}

function renderBreakdown(required, optional) {
    breakdown.innerHTML = "";
    for (const [label, tally] of [["Required", required], ["Nice to have", optional]]) {
        if (!tally || tally.total === 0) continue;
        const item = document.createElement("div");
        item.className = "breakdown-item";
        const text = document.createElement("div");
        text.innerHTML = `${label}: <strong></strong>`;
        text.querySelector("strong").textContent = `${tally.matched} / ${tally.total}`;
        const bar = document.createElement("div");
        bar.className = "bar";
        const fill = document.createElement("span");
        fill.style.width = "0%";
        bar.appendChild(fill);
        item.append(text, bar);
        breakdown.appendChild(item);
        requestAnimationFrame(() => (fill.style.width = `${(100 * tally.matched) / tally.total}%`));
    }
}

function animateScore(target) {
    const start = Number(matchPercentSpan.textContent) || 0;
    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const duration = reduceMotion ? 0 : 600;
    const startTime = performance.now();

    function tick(now) {
        const progress = duration === 0 ? 1 : Math.min((now - startTime) / duration, 1);
        const value = Math.round(start + (target - start) * progress);
        matchPercentSpan.textContent = value;
        scoreCircle.style.setProperty("--score", value);
        if (progress < 1) requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
}

function scoreColor(score) {
    if (score >= 80) return "#22c55e";
    if (score >= 50) return "#eab308";
    if (score > 0) return "#f97316";
    return "#ef4444";
}

function buildScoreMessage(score, data) {
    const matched = (data.skillsInBoth || []).length;
    const total = matched + (data.skillsMissing || []).length;
    if (total === 0) {
        return "The job description doesn't mention any skills we track. Try pasting the requirements section.";
    }
    const required = data.required || { matched: 0, total: 0 };
    const missingRequired = required.total - required.matched;
    let summary = `You cover ${matched} of the ${total} skills this job mentions. `;
    if (required.total > 0 && missingRequired === 0) {
        summary += "All required skills are covered. ";
    } else if (missingRequired > 0) {
        summary += `${missingRequired} required skill${missingRequired === 1 ? " is" : "s are"} missing. `;
    }
    if (required.total > 0 && missingRequired === 0 && score < 80) {
        return summary + "You meet the core requirements. Adding the nice-to-have skills you actually have will make it stronger.";
    }
    if (score >= 80) {
        return summary + "Strong alignment. With minor tweaks to highlight key skills, this resume is a great fit.";
    } else if (score >= 50) {
        return summary + "Decent match. Focus on adding the missing skills the role emphasizes.";
    } else if (score > 0) {
        return summary + "Low match. Tailor your resume more, or consider roles closer to your current stack.";
    }
    return summary + "No overlap yet. Add the missing skills you actually have, using the job's wording.";
}

function flashLabel(button, text) {
    const original = button.textContent;
    button.textContent = text;
    setTimeout(() => (button.textContent = original), 1500);
}

// ---- File upload (button or drag-and-drop) ----

let uploadTarget = "resume";

document.querySelectorAll(".upload-btn").forEach((btn) =>
    btn.addEventListener("click", () => {
        uploadTarget = btn.dataset.target;
        fileInput.value = "";
        fileInput.click();
    })
);

fileInput.addEventListener("change", () => {
    if (fileInput.files[0]) loadFile(fileInput.files[0], uploadTarget);
});

document.querySelectorAll(".drop-zone").forEach((zone) => {
    const target = zone.dataset.target;
    zone.addEventListener("dragover", (e) => {
        if (![...e.dataTransfer.types].includes("Files")) return;
        e.preventDefault();
        zone.classList.add("dragging");
    });
    zone.addEventListener("dragleave", (e) => {
        if (!zone.contains(e.relatedTarget)) zone.classList.remove("dragging");
    });
    zone.addEventListener("drop", (e) => {
        zone.classList.remove("dragging");
        const file = e.dataTransfer.files[0];
        if (!file) return;
        e.preventDefault();
        loadFile(file, target);
    });
});

// A file dropped outside the boxes would otherwise open in the tab and leave the page.
for (const type of ["dragover", "drop"]) {
    window.addEventListener(type, (e) => {
        if (e.dataTransfer && [...e.dataTransfer.types].includes("Files")) e.preventDefault();
    });
}

async function loadFile(file, target) {
    const textarea = document.getElementById(target);
    const zone = textarea.closest(".drop-zone");
    const overlay = zone.querySelector(".drop-overlay");

    if (file.size > 5 * 1024 * 1024) {
        setFieldStatus(target, "That file is too large (max 5 MB).", true);
        return;
    }

    overlay.textContent = `Reading ${file.name}…`;
    zone.classList.add("loading");
    setFieldStatus(target, "");

    try {
        const body = new FormData();
        body.append("file", file);
        const response = await fetch("/api/extract", { method: "POST", body });
        const data = await response.json().catch(() => ({}));
        if (!response.ok) throw new Error(data.error || `Couldn't read the file (${response.status}).`);

        textarea.value = data.text;
        const words = data.text.split(/\s+/).filter(Boolean).length;
        setFieldStatus(
            target,
            `Loaded ${file.name} (${words.toLocaleString()} words)` +
                (data.truncated ? ". It was long, so only the first part was kept." : ". Check the text, then analyze.")
        );
    } catch (err) {
        setFieldStatus(
            target,
            err instanceof TypeError ? "Could not reach the server. Is the backend running?" : err.message,
            true
        );
    } finally {
        zone.classList.remove("loading");
        overlay.textContent = "Drop file to load text";
    }
}

function setFieldStatus(target, message, isError = false) {
    const el = document.getElementById(`${target}Status`);
    el.textContent = message;
    el.classList.toggle("error", isError);
}

// Show how many skills the matcher knows about.
fetch("/api/skills")
    .then((r) => (r.ok ? r.json() : []))
    .then((skills) => {
        if (skills.length) {
            document.getElementById("skillCount").textContent =
                `Checks ${skills.length} skills, including ${skills.slice(0, 5).join(", ")} and more.`;
        }
    })
    .catch(() => {});
