/* EcoTwins Phase 08 dashboard. Read-only rendering; mutations only via explicit POST actions.
   No domain-state mutation on GET. Labels: SIMULATED / SIMULATED_ESTIMATE / STALE / UNAVAILABLE. */
"use strict";

const API = "/api/demo";
let currentRunId = null;

function el(id) { return document.getElementById(id); }
function safe(text) {
    if (text === null || text === undefined) return "";
    return String(text)
        .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}
// Defensive client-side scrub of forbidden keys in case anything slips through.
const FORBIDDEN = ["description", "payload", "privateKey", "signature", "ciphertext", "secret", "credential", "wrappedKey", "iv"];
function scrub(obj) {
    if (Array.isArray(obj)) return obj.map(scrub);
    if (obj && typeof obj === "object") {
        const out = {};
        for (const k of Object.keys(obj)) {
            const lk = k.toLowerCase();
            if (FORBIDDEN.some(t => lk.includes(t.toLowerCase()))) { out[k] = "[REDACTED]"; continue; }
            out[k] = scrub(obj[k]);
        }
        return out;
    }
    return obj;
}

async function getJson(path) {
    const res = await fetch(API + path);
    if (!res.ok) throw new Error("GET " + path + " -> " + res.status);
    return scrub(await res.json());
}
async function postJson(path, body) {
    const res = await fetch(API + path, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body || {})
    });
    if (!res.ok) throw new Error("POST " + path + " -> " + res.status);
    return scrub(await res.json());
}

function renderAvailability(section, label) {
    if (!section) return `<p class="muted">${label}: no data</p>`;
    const a = section.availability || "UNAVAILABLE";
    const cls = a === "AVAILABLE" ? "label-simulated" : a === "STALE" ? "label-stale" : "label-unavailable";
    let html = `<span class="${cls}">${safe(a)}</span>`;
    if (a !== "AVAILABLE" && section.reason) html += ` <span class="muted">${safe(section.reason)}</span>`;
    return html;
}

async function loadScenarios() {
    const scenarios = await getJson("/scenarios");
    const sel = el("scenario-select");
    sel.innerHTML = "";
    for (const s of scenarios) {
        const opt = document.createElement("option");
        opt.value = s.scenarioId; opt.textContent = s.scenarioId + " — " + s.name;
        sel.appendChild(opt);
    }
}

async function loadView(runId) {
    if (!runId) return;
    const view = await getJson(`/runs/${encodeURIComponent(runId)}/view`);
    el("traffic-section").innerHTML = renderAvailability(view.traffic, "traffic");
    el("emissions-section").innerHTML = renderAvailability(view.emissions, "emissions");
    el("forecast-section").innerHTML = renderAvailability(view.forecast, "forecast");
    el("predicted-events-section").innerHTML = renderAvailability(view.predictedEvents, "predictedEvents");
    el("proposals-section").innerHTML = renderAvailability(view.proposals, "proposals");
    el("commands-section").innerHTML = renderAvailability(view.commands, "commands");
    el("reports-section").innerHTML = renderAvailability(view.reports, "reports");
    el("active-emergencies-section").innerHTML = renderAvailability(view.activeEmergencies, "activeEmergencies");
    el("urgency-order-section").innerHTML = renderAvailability(view.urgencyOrder, "urgencyOrder");
    el("rescue-cases-section").innerHTML = renderAvailability(view.rescueCases, "rescueCases");
    el("security-section").innerHTML = renderAvailability(view.security, "security");
    el("scenario-status").textContent = `run=${view.runId} status=${view.runStatus} warnings=${(view.warnings || []).length}`;
}

async function loadEvaluation(runId) {
    if (!runId) return;
    try {
        const reports = await getJson(`/runs/${encodeURIComponent(runId)}/evaluation`);
        el("evaluation-section").innerHTML = reports.length
            ? `<pre>${safe(JSON.stringify(reports, null, 2))}</pre>`
            : `<span class="label-unavailable">UNAVAILABLE</span>`;
    } catch (e) { el("evaluation-section").textContent = "UNAVAILABLE"; }
}
async function loadAudit(runId) {
    if (!runId) return;
    try {
        const trace = await getJson(`/runs/${encodeURIComponent(runId)}/audit`);
        el("audit-section").innerHTML = `<pre>${safe(JSON.stringify(trace, null, 2))}</pre>`;
    } catch (e) { el("audit-section").textContent = "UNAVAILABLE"; }
}

async function refresh() {
    if (!currentRunId) return;
    await loadView(currentRunId);
    await loadEvaluation(currentRunId);
    await loadAudit(currentRunId);
}

function wire() {
    el("btn-start").addEventListener("click", async () => {
        const scenarioId = el("scenario-select").value;
        const run = await postJson(`/scenarios/${encodeURIComponent(scenarioId)}/start`, {});
        currentRunId = run.runId; await refresh();
    });
    el("btn-pause").addEventListener("click", async () => { if (currentRunId) { await postJson(`/runs/${currentRunId}/pause`, {}); await refresh(); } });
    el("btn-resume").addEventListener("click", async () => { if (currentRunId) { await postJson(`/runs/${currentRunId}/resume`, {}); await refresh(); } });
    el("btn-step").addEventListener("click", async () => { if (currentRunId) { await postJson(`/runs/${currentRunId}/step`, {}); await refresh(); } });
    el("btn-abort").addEventListener("click", async () => { if (currentRunId) { await postJson(`/runs/${currentRunId}/abort`, { reason: "user abort" }); await refresh(); } });
    el("btn-reset").addEventListener("click", async () => {
        if (currentRunId) { const run = await postJson(`/runs/${currentRunId}/reset`, {}); currentRunId = run.runId; await refresh(); }
    });
}

window.addEventListener("DOMContentLoaded", async () => {
    wire();
    try { await loadScenarios(); } catch (e) { /* leave empty */ }
});
