const STORAGE_QUOTA_BYTES = 5 * 1024 * 1024 * 1024;

const state = {
    mode: "login",
    page: "dashboard",
    token: localStorage.getItem("cloudvault.token"),
    user: JSON.parse(localStorage.getItem("cloudvault.user") || "null"),
    files: []
};

const authView = document.getElementById("authView");
const vaultView = document.getElementById("vaultView");
const authTitle = document.getElementById("authTitle");
const authModeButton = document.getElementById("authModeButton");
const authSubmit = document.getElementById("authSubmit");
const authForm = document.getElementById("authForm");
const nameGroup = document.getElementById("nameGroup");
const nameInput = document.getElementById("nameInput");
const emailInput = document.getElementById("emailInput");
const passwordInput = document.getElementById("passwordInput");
const userName = document.getElementById("userName");
const userInitials = document.getElementById("userInitials");
const sidebarEmail = document.getElementById("sidebarEmail");
const logoutButton = document.getElementById("logoutButton");
const uploadForm = document.getElementById("uploadForm");
const fileInput = document.getElementById("fileInput");
const searchInput = document.getElementById("searchInput");
const refreshButton = document.getElementById("refreshButton");
const fileList = document.getElementById("fileList");
const recentList = document.getElementById("recentList");
const emptyState = document.getElementById("emptyState");
const recentEmpty = document.getElementById("recentEmpty");
const fileCount = document.getElementById("fileCount");
const largestFile = document.getElementById("largestFile");
const latestUpload = document.getElementById("latestUpload");
const storagePercent = document.getElementById("storagePercent");
const storageLimit = document.getElementById("storageLimit");
const storageMeterFill = document.getElementById("storageMeterFill");
const storageMeterText = document.getElementById("storageMeterText");
const pageTitle = document.getElementById("pageTitle");
const pageEyebrow = document.getElementById("pageEyebrow");
const toast = document.getElementById("toast");

const pageMeta = {
    dashboard: ["Dashboard", "Storage overview"],
    files: ["Files", "My files"],
    upload: ["Upload", "Add a file"],
    about: ["Architecture", "Project stack"]
};

function apiHeaders(json = true) {
    const headers = {};
    if (json) {
        headers["Content-Type"] = "application/json";
    }
    if (state.token) {
        headers.Authorization = `Bearer ${state.token}`;
    }
    return headers;
}

async function request(url, options = {}) {
    const response = await fetch(url, options);
    const contentType = response.headers.get("content-type") || "";

    if (!response.ok) {
        let message = "Something went wrong";
        if (contentType.includes("application/json")) {
            const body = await response.json();
            message = body.message || body.error || message;
        }
        throw new Error(message);
    }

    if (contentType.includes("application/json")) {
        return response.json();
    }

    return response;
}

function showToast(message, type = "success") {
    toast.textContent = message;
    toast.classList.toggle("error", type === "error");
    toast.classList.remove("hidden");
    window.clearTimeout(showToast.timer);
    showToast.timer = window.setTimeout(() => toast.classList.add("hidden"), 3000);
}

function setMode(mode) {
    state.mode = mode;
    const isRegister = mode === "register";
    authTitle.textContent = isRegister ? "Create account" : "Sign in";
    authSubmit.textContent = isRegister ? "Create account" : "Sign in";
    authModeButton.textContent = isRegister ? "Sign in instead" : "Create account instead";
    nameGroup.classList.toggle("hidden", !isRegister);
    nameInput.required = isRegister;
    passwordInput.autocomplete = isRegister ? "new-password" : "current-password";
}

function setSession(auth) {
    state.token = auth.token;
    state.user = auth.user;
    localStorage.setItem("cloudvault.token", auth.token);
    localStorage.setItem("cloudvault.user", JSON.stringify(auth.user));
}

function clearSession() {
    state.token = null;
    state.user = null;
    state.files = [];
    localStorage.removeItem("cloudvault.token");
    localStorage.removeItem("cloudvault.user");
}

function initials(name) {
    return String(name || "CloudVault")
        .split(/\s+/)
        .filter(Boolean)
        .slice(0, 2)
        .map((part) => part[0].toUpperCase())
        .join("");
}

function renderShell() {
    const loggedIn = Boolean(state.token);
    authView.classList.toggle("hidden", loggedIn);
    vaultView.classList.toggle("hidden", !loggedIn);

    if (loggedIn) {
        userName.textContent = state.user?.name || "User";
        userInitials.textContent = initials(state.user?.name);
        sidebarEmail.textContent = state.user?.email || "Signed in";
        setPage(state.page);
        loadFiles();
    }
}

function setPage(page) {
    state.page = page;
    document.querySelectorAll(".page").forEach((section) => {
        section.classList.toggle("active-page", section.id === `${page}Page`);
    });
    document.querySelectorAll(".nav-link").forEach((button) => {
        button.classList.toggle("active", button.dataset.page === page);
    });
    const [eyebrow, title] = pageMeta[page] || pageMeta.dashboard;
    pageEyebrow.textContent = eyebrow;
    pageTitle.textContent = title;
}

function formatBytes(bytes) {
    if (!bytes) {
        return "0 B";
    }
    const units = ["B", "KB", "MB", "GB"];
    const index = Math.min(Math.floor(Math.log(bytes) / Math.log(1024)), units.length - 1);
    const value = bytes / Math.pow(1024, index);
    return `${value.toFixed(value >= 10 || index === 0 ? 0 : 1)} ${units[index]}`;
}

function formatDate(value) {
    return new Intl.DateTimeFormat(undefined, {
        dateStyle: "medium",
        timeStyle: "short"
    }).format(new Date(value));
}

function escapeHtml(value) {
    return String(value)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll("\"", "&quot;")
        .replaceAll("'", "&#039;");
}

function fileMarkup(file) {
    return `
        <div class="file-main">
            <span class="file-name" title="${escapeHtml(file.originalName)}">${escapeHtml(file.originalName)}</span>
            <div class="file-meta">
                <span>${escapeHtml(file.contentType || "File")}</span>
                <span>${formatBytes(file.fileSize)}</span>
                <span>${formatDate(file.uploadedAt)}</span>
            </div>
        </div>
        <div class="file-actions">
            <button class="file-action" type="button" data-action="download" data-id="${file.id}">Download</button>
            <button class="file-action danger" type="button" data-action="delete" data-id="${file.id}">Delete</button>
        </div>
    `;
}

function renderList(target, files) {
    target.innerHTML = "";
    files.forEach((file) => {
        const row = document.createElement("article");
        row.className = "file-row";
        row.innerHTML = fileMarkup(file);
        target.appendChild(row);
    });
}

function renderStats(files) {
    const totalBytes = files.reduce((total, file) => total + (file.fileSize || 0), 0);
    const percent = Math.min((totalBytes / STORAGE_QUOTA_BYTES) * 100, 100);
    const sortedByDate = [...files].sort((a, b) => new Date(b.uploadedAt) - new Date(a.uploadedAt));
    const biggest = files.reduce((max, file) => Math.max(max, file.fileSize || 0), 0);

    fileCount.textContent = String(files.length);
    largestFile.textContent = formatBytes(biggest);
    latestUpload.textContent = sortedByDate[0] ? `Latest: ${formatDate(sortedByDate[0].uploadedAt)}` : "No uploads yet";
    storagePercent.textContent = `${percent.toFixed(percent >= 10 ? 0 : 1)}%`;
    storageLimit.textContent = `of ${formatBytes(STORAGE_QUOTA_BYTES)}`;
    storageMeterFill.style.width = `${percent}%`;
    storageMeterText.textContent = `${formatBytes(totalBytes)} used`;
}

function renderFiles(files) {
    const sorted = [...files].sort((a, b) => new Date(b.uploadedAt) - new Date(a.uploadedAt));
    renderStats(sorted);
    renderList(fileList, sorted);
    renderList(recentList, sorted.slice(0, 3));
    emptyState.classList.toggle("hidden", sorted.length > 0);
    recentEmpty.classList.toggle("hidden", sorted.length > 0);
}

async function loadFiles() {
    try {
        const term = searchInput.value.trim();
        const url = term ? `/api/files/search?name=${encodeURIComponent(term)}` : "/api/files";
        state.files = await request(url, { headers: apiHeaders(false) });
        renderFiles(state.files);
    } catch (error) {
        if (error.message.includes("Unauthorized") || error.message.includes("403")) {
            clearSession();
            renderShell();
        }
        showToast(error.message, "error");
    }
}

authModeButton.addEventListener("click", () => {
    setMode(state.mode === "login" ? "register" : "login");
});

authForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const isRegister = state.mode === "register";
    const payload = {
        email: emailInput.value.trim(),
        password: passwordInput.value
    };

    if (isRegister) {
        payload.name = nameInput.value.trim();
    }

    try {
        authSubmit.disabled = true;
        const auth = await request(`/api/auth/${isRegister ? "register" : "login"}`, {
            method: "POST",
            headers: apiHeaders(),
            body: JSON.stringify(payload)
        });
        setSession(auth);
        authForm.reset();
        renderShell();
        showToast(isRegister ? "Account created" : "Signed in");
    } catch (error) {
        showToast(error.message, "error");
    } finally {
        authSubmit.disabled = false;
    }
});

document.querySelectorAll("[data-page]").forEach((button) => {
    button.addEventListener("click", () => setPage(button.dataset.page));
});

document.querySelectorAll("[data-page-target]").forEach((button) => {
    button.addEventListener("click", () => setPage(button.dataset.pageTarget));
});

logoutButton.addEventListener("click", () => {
    clearSession();
    renderShell();
    showToast("Signed out");
});

uploadForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const file = fileInput.files[0];
    if (!file) {
        return;
    }

    const formData = new FormData();
    formData.append("file", file);

    try {
        await request("/api/files/upload", {
            method: "POST",
            headers: apiHeaders(false),
            body: formData
        });
        uploadForm.reset();
        searchInput.value = "";
        await loadFiles();
        setPage("files");
        showToast("File uploaded to S3");
    } catch (error) {
        showToast(error.message, "error");
    }
});

searchInput.addEventListener("input", () => {
    window.clearTimeout(searchInput.timer);
    searchInput.timer = window.setTimeout(loadFiles, 250);
});

refreshButton.addEventListener("click", loadFiles);

document.addEventListener("click", async (event) => {
    const button = event.target.closest("button[data-action]");
    if (!button) {
        return;
    }

    const id = button.dataset.id;
    const action = button.dataset.action;

    try {
        if (action === "download") {
            const response = await request(`/api/files/download/${id}`, { headers: apiHeaders(false) });
            const blob = await response.blob();
            const file = state.files.find((item) => String(item.id) === String(id));
            const link = document.createElement("a");
            link.href = URL.createObjectURL(blob);
            link.download = file?.originalName || "cloudvault-file";
            document.body.appendChild(link);
            link.click();
            link.remove();
            URL.revokeObjectURL(link.href);
            return;
        }

        await request(`/api/files/${id}`, {
            method: "DELETE",
            headers: apiHeaders(false)
        });
        await loadFiles();
        showToast("File deleted");
    } catch (error) {
        showToast(error.message, "error");
    }
});

setMode("login");
renderShell();
