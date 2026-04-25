const scrollGrid = document.getElementById("scroll-grid");
const previewTitle = document.getElementById("preview-title");
const previewMeta = document.getElementById("preview-meta");
const previewCopy = document.getElementById("preview-copy");
const previewDownload = document.getElementById("preview-download");
const refreshButton = document.getElementById("refresh-scrolls");

const loginForm = document.getElementById("login-form");
const registerForm = document.getElementById("register-form");
const uploadForm = document.getElementById("upload-form");

const loginMessage = document.getElementById("login-message");
const registerMessage = document.getElementById("register-message");
const uploadMessage = document.getElementById("upload-message");

const formatBytes = (value) => {
  if (!Number.isFinite(value) || value <= 0) return "0 B";
  const units = ["B", "KB", "MB"];
  let size = value;
  let index = 0;
  while (size >= 1024 && index < units.length - 1) {
    size /= 1024;
    index += 1;
  }
  return `${size.toFixed(index === 0 ? 0 : 1)} ${units[index]}`;
};

const setMessage = (element, text, type = "") => {
  element.textContent = text;
  element.className = `form-message ${type}`.trim();
};

const requestJson = async (url, options = {}) => {
  const response = await fetch(url, {
    headers: {
      "Content-Type": "application/json",
      ...(options.headers ?? {}),
    },
    ...options,
  });
  const text = await response.text();
  const data = text ? JSON.parse(text) : {};
  if (!response.ok) {
    throw new Error(data.message || data.error || "Request failed");
  }
  return data;
};

const renderScrollCard = (scroll) => {
  const article = document.createElement("article");
  article.className = "scroll-card";
  article.tabIndex = 0;
  article.innerHTML = `
    <p class="label">${scroll.type === "application/pdf" ? "PDF" : "Text scroll"}</p>
    <h5>${scroll.title}</h5>
    <p>Stored by <strong>${scroll.ownerId}</strong></p>
    <div class="meta">
      <div>${formatBytes(scroll.sizeBytes)}</div>
      <div>${new Date(scroll.uploadedAt).toLocaleString()}</div>
    </div>
  `;
  article.addEventListener("click", () => loadPreview(scroll));
  article.addEventListener("keydown", (event) => {
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      loadPreview(scroll);
    }
  });
  return article;
};

const loadScrolls = async () => {
  scrollGrid.innerHTML = "<p class=\"preview-meta\">Loading collection...</p>";
  try {
    const data = await requestJson("/api/scrolls");
    scrollGrid.innerHTML = "";
    if (!data.items?.length) {
      scrollGrid.innerHTML = "<p class=\"preview-meta\">No scrolls yet. Upload the first one below.</p>";
      return;
    }
    data.items.forEach((scroll) => scrollGrid.appendChild(renderScrollCard(scroll)));
    loadPreview(data.items[0]);
  } catch (error) {
    scrollGrid.innerHTML = `<p class="form-message error">${error.message}</p>`;
  }
};

const loadPreview = async (scroll) => {
  previewTitle.textContent = scroll.title;
  previewMeta.textContent = `Loading preview for ${scroll.ownerId}...`;
  previewCopy.textContent = "Loading preview...";
  previewDownload.hidden = false;
  previewDownload.href = `/api/scrolls/${scroll.id}/download`;
  try {
    const data = await requestJson(`/api/scrolls/${scroll.id}/preview`);
    const preview = data.preview;
    previewMeta.textContent = `${preview.ownerId} · ${formatBytes(preview.sizeBytes)} · ${new Date(preview.uploadedAt).toLocaleString()}`;
    previewCopy.textContent = preview.headText || "Binary preview available. Download to inspect the full file.";
  } catch (error) {
    previewMeta.textContent = "Preview unavailable";
    previewCopy.textContent = error.message;
  }
};

loginForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const formData = new FormData(loginForm);
  setMessage(loginMessage, "Signing in...");
  try {
    const payload = Object.fromEntries(formData.entries());
    const data = await requestJson("/api/auth/login", {
      method: "POST",
      body: JSON.stringify(payload),
    });
    setMessage(loginMessage, `Welcome back, ${data.user.fullName || data.user.username}.`, "success");
  } catch (error) {
    setMessage(loginMessage, error.message, "error");
  }
});

registerForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const formData = new FormData(registerForm);
  setMessage(registerMessage, "Creating account...");
  try {
    const payload = Object.fromEntries(formData.entries());
    const data = await requestJson("/api/auth/register", {
      method: "POST",
      body: JSON.stringify(payload),
    });
    setMessage(registerMessage, `${data.user.username} is ready to browse the archive.`, "success");
    registerForm.reset();
  } catch (error) {
    setMessage(registerMessage, error.message, "error");
  }
});

uploadForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const formData = new FormData(uploadForm);
  setMessage(uploadMessage, "Uploading scroll...");
  try {
    const payload = {
      title: formData.get("title"),
      ownerId: formData.get("ownerId"),
      type: "text/plain",
      contentBase64: btoa(unescape(encodeURIComponent(formData.get("content")))),
    };
    await requestJson("/api/scrolls", {
      method: "POST",
      body: JSON.stringify(payload),
    });
    setMessage(uploadMessage, "Scroll uploaded into the archive.", "success");
    uploadForm.reset();
    await loadScrolls();
  } catch (error) {
    setMessage(uploadMessage, error.message, "error");
  }
});

refreshButton.addEventListener("click", loadScrolls);
loadScrolls();
