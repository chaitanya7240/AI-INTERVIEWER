const resumeFile = document.getElementById("resume");
const description = document.getElementById("job-description");
const checkButton = document.getElementById("check-resume");
const checkStatus = document.getElementById("check-status");
const resultDialog = document.getElementById("resume-result");
let activeCheck;

function updateCheck() {
    activeCheck?.abort();
    activeCheck = null;
    checkButton.disabled = false;
    checkStatus.textContent = "";
    resumeFile.setCustomValidity(resumeFile.files[0]?.size > 10 * 1024 * 1024
        ? "Choose a PDF that is 10 MB or smaller." : "");
    const basis = document.getElementById("check-basis");
    if (description.value.trim()) {
        basis.textContent = "Matches your résumé against the pasted job description.";
    } else if (roleSelect.value && !roleSelect.disabled) {
        basis.textContent = "Uses the " + roleSelect.value + " practice profile.";
    } else {
        basis.textContent = "Upload a résumé for a general check, or select a role for a skill match.";
    }
}

function showItems(id, values) {
    const items = values.map(value => {
        const item = document.createElement("li");
        item.textContent = value;
        return item;
    });
    document.getElementById(id).replaceChildren(...items);
}

function showResumeResult(result) {
    const total = result.matched.length + result.missing.length;
    const checks = result.passed.length + result.suggestions.length;
    document.getElementById("resume-score").textContent = result.score + "/100";
    document.getElementById("resume-basis").textContent = result.basis;
    document.getElementById("resume-points").textContent = total
        ? "Skills " + result.keywordPoints + "/60 · Résumé checks " + result.resumePoints + "/40"
        : "Based on " + checks + " equally weighted résumé checks.";
    document.getElementById("keyword-match").hidden = total === 0;
    document.getElementById("keyword-heading").textContent = result.matched.length + " of " + total + " skills matched";
    document.getElementById("no-matches").hidden = result.matched.length > 0;
    document.getElementById("missing-block").hidden = result.missing.length === 0;
    document.getElementById("suggestion-block").hidden = result.suggestions.length === 0;
    document.getElementById("passed-heading").textContent = result.passed.length + " of " + checks + " résumé checks passed";
    document.getElementById("passed-block").open = result.suggestions.length === 0;
    showItems("matched-skills", result.matched);
    showItems("missing-skills", result.missing);
    showItems("resume-suggestions", result.suggestions);
    showItems("resume-passed", result.passed);
    resultDialog.showModal();
    resultDialog.scrollTop = 0;
}

async function checkResume() {
    if (!resumeFile.reportValidity() || activeCheck) return;
    if (companySelect.value && roleSelect.disabled && !description.value.trim()) {
        checkStatus.textContent = "Wait for the roles to load or clear the company for a general check.";
        return;
    }
    const request = new AbortController();
    activeCheck = request;
    checkButton.disabled = true;
    checkStatus.textContent = "Checking your résumé…";
    const data = new FormData();
    data.append("resume_pdf", resumeFile.files[0]);
    data.append("description", description.value.trim());
    if (!roleSelect.disabled && !description.value.trim()) {
        data.append("company", companySelect.value);
        data.append("role", roleSelect.value);
    }
    try {
        const response = await fetch("/resume-check", {method: "POST", body: data, signal: request.signal});
        const result = await response.json();
        if (request !== activeCheck) return;
        if (!response.ok) {
            checkStatus.textContent = result.msg || "Could not read this PDF. Check the file and try again.";
            return;
        }
        checkStatus.textContent = "";
        showResumeResult(result);
    } catch (error) {
        if (error.name !== "AbortError") checkStatus.textContent = "Could not check the résumé. Please try again.";
    } finally {
        if (request === activeCheck) {
            activeCheck = null;
            checkButton.disabled = false;
        }
    }
}

for (const field of [resumeFile, companySelect, roleSelect]) field.addEventListener("change", updateCheck);
description.addEventListener("input", updateCheck);
checkButton.addEventListener("click", checkResume);
document.getElementById("close-result").addEventListener("click", () => resultDialog.close());
// Carry inputs to the comparison page without keeping personal data in browser storage or URLs.
const compareForm = document.getElementById("compare-form");
compareForm.addEventListener("formdata", ({formData}) => {
    if (resumeFile.files.length) formData.append("resume_pdf", resumeFile.files[0]);
    formData.append("description", description.value);
    if (!roleSelect.disabled && !description.value.trim()) {
        formData.append("company", companySelect.value);
        formData.append("role", roleSelect.value);
    }
});
document.querySelector('nav a[href="/resume-compare"]').addEventListener("click", event => {
    if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    if (!resumeFile.files.length && !description.value.trim() && roleSelect.disabled) return;
    event.preventDefault();
    if (resumeFile.files.length && !resumeFile.reportValidity()) return;
    compareForm.requestSubmit();
});
updateCheck();
