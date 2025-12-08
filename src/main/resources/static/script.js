const form = document.getElementById("matchForm");
const resultsDiv = document.getElementById("results");
const matchPercentSpan = document.getElementById("matchPercent");
const scoreMessage = document.getElementById("scoreMessage");

const listBoth = document.getElementById("skillsBoth");
const listMissing = document.getElementById("skillsMissing");
const listExtra = document.getElementById("skillsExtra");

const btnText = document.getElementById("btnText");
const btnSpinner = document.getElementById("btnSpinner");

form.addEventListener("submit", async (e) => {
    e.preventDefault();

    const resumeText = document.getElementById("resume").value;
    const jobText = document.getElementById("job").value;

    if (!resumeText.trim() || !jobText.trim()) {
        alert("Please paste both your resume and the job description.");
        return;
    }

    setLoading(true);

    try {
        const response = await fetch("http://localhost:8080/api/match", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ resumeText, jobText }),
        });

        if (!response.ok) {
            throw new Error("Server error");
        }

        const data = await response.json();
        displayResults(data);
    } catch (err) {
        console.error(err);
        alert("Something went wrong. Make sure the backend is running on port 8080.");
    } finally {
        setLoading(false);
    }
});

function setLoading(isLoading) {
    if (isLoading) {
        btnText.textContent = "Analyzing…";
        btnSpinner.classList.remove("hidden");
    } else {
        btnText.textContent = "Analyze Match";
        btnSpinner.classList.add("hidden");
    }
}

function displayResults(data) {
    animateScore(Number(data.matchPercent) || 0);

    renderList(listBoth, data.skillsInBoth);
    renderList(listMissing, data.skillsMissing);
    renderList(listExtra, data.skillsExtra);

    scoreMessage.textContent = buildScoreMessage(data.matchPercent);

    resultsDiv.classList.remove("hidden");
}

function renderList(ul, items) {
    ul.innerHTML = "";
    if (!items || items.length === 0) {
        const li = document.createElement("li");
        li.textContent = "None";
        ul.appendChild(li);
        return;
    }
    items.forEach((skill) => {
        const li = document.createElement("li");
        li.textContent = skill;
        ul.appendChild(li);
    });
}

function animateScore(target) {
    const start = Number(matchPercentSpan.textContent) || 0;
    const duration = 600;
    const startTime = performance.now();

    function tick(now) {
        const progress = Math.min((now - startTime) / duration, 1);
        const value = Math.round(start + (target - start) * progress);
        matchPercentSpan.textContent = value;
        if (progress < 1) {
            requestAnimationFrame(tick);
        }
    }
    requestAnimationFrame(tick);
}

function buildScoreMessage(score) {
    const n = Number(score) || 0;
    if (n >= 80) {
        return "Strong alignment. With minor tweaks to highlight key skills, this resume is a great fit.";
    } else if (n >= 50) {
        return "Decent match. Focus on adding the missing skills the role emphasizes.";
    } else if (n > 0) {
        return "Low match. You may want to tailor your resume more or consider roles closer to your current stack.";
    } else {
        return "No overlap found in the tracked skills. Try expanding the skill list in the backend or adjust your text.";
    }
}
