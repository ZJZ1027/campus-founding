(() => {
  const state = {
    token: localStorage.getItem("cf_token") || "",
    userId: localStorage.getItem("cf_userId") || "",
    nickname: localStorage.getItem("cf_nickname") || "",
    items: [],
    selectedId: null,
  };

  const $ = (id) => document.getElementById(id);
  const toastEl = $("toast");

  function toast(msg, isError = false) {
    toastEl.textContent = msg;
    toastEl.classList.toggle("error", isError);
    toastEl.classList.add("show");
    clearTimeout(toastEl._t);
    toastEl._t = setTimeout(() => toastEl.classList.remove("show"), 2800);
  }

  function saveSession({ token, userId, nickname }) {
    state.token = token || "";
    state.userId = userId != null ? String(userId) : "";
    state.nickname = nickname || "";
    localStorage.setItem("cf_token", state.token);
    localStorage.setItem("cf_userId", state.userId);
    localStorage.setItem("cf_nickname", state.nickname);
    renderSession();
  }

  async function clearSession() {
    let serverOk = true;
    try {
      if (state.token) {
        await api("/api/auth/logout", { method: "POST", auth: true });
      }
    } catch (e) {
      // 服务端删 Key 失败时仍清本地，避免页面卡在“已登录”
      serverOk = false;
      toast(e.message || "服务端退出失败，已清除本地登录", true);
    }
    saveSession({ token: "", userId: "", nickname: "" });
    if (serverOk) toast("已退出");
  }

  function renderSession() {
    const label = $("whoLabel");
    if (state.token) {
      label.textContent = `${state.nickname || "用户"} · id ${state.userId}`;
      label.classList.remove("is-guest");
    } else {
      label.textContent = "未登录";
      label.classList.add("is-guest");
    }
    $("logoutBtn").classList.toggle("hidden", !state.token);
  }

  function goLogin() {
    showView("account");
    $("loginForm").classList.remove("hidden");
    $("registerForm").classList.add("hidden");
    document.querySelectorAll("[data-auth-tab]").forEach((el) => {
      el.classList.toggle("is-on", el.dataset.authTab === "login");
    });
  }

  async function api(path, options = {}) {
    const headers = Object.assign({ "Content-Type": "application/json" }, options.headers || {});
    if (options.auth) {
      if (!state.token) {
        throw new Error("请先登录");
      }
      headers["X-Token"] = state.token;
    }
    const res = await fetch(path, { ...options, headers });
    const text = await res.text();
    let body = null;
    try {
      body = text ? JSON.parse(text) : null;
    } catch {
      throw new Error(text || `HTTP ${res.status}`);
    }
    if (!res.ok || (body && typeof body.code === "number" && body.code !== 0)) {
      const msg = (body && body.message) || `请求失败 (${res.status})`;
      if (msg === "请先登录" && state.token) {
        saveSession({ token: "", userId: "", nickname: "" });
      }
      throw new Error(msg);
    }
    return body ? body.data : null;
  }

  const STATUS_TEXT = {
    OPEN: "招领中",
    CLAIMED: "已认领",
    PENDING: "待确认",
    APPROVED: "已通过",
    REJECTED: "已拒绝",
  };

  function statusBadge(status) {
    const text = STATUS_TEXT[status] || status;
    return `<span class="badge badge-${status}">${text}</span>`;
  }

  function typeBadge(type) {
    return `<span class="badge badge-${type}">${type === "LOST" ? "失物" : "拾物"}</span>`;
  }

  async function loadItems() {
    const type = $("filterType").value;
    const status = $("filterStatus").value;
    const q = new URLSearchParams();
    if (type) q.set("type", type);
    if (status) q.set("status", status);
    const qs = q.toString();
    state.items = (await api(`/api/items${qs ? `?${qs}` : ""}`)) || [];
    renderItemList();
    if (state.selectedId) {
      const still = state.items.find((i) => i.id === state.selectedId);
      if (still) {
        await selectItem(state.selectedId);
      } else {
        state.selectedId = null;
        $("detailEmpty").classList.remove("hidden");
        $("detailBody").classList.add("hidden");
      }
    }
  }

  function renderItemList() {
    const box = $("itemList");
    const count = $("itemCount");
    if (count) count.textContent = `共 ${state.items.length} 条`;
    if (!state.items.length) {
      box.innerHTML = `<div class="empty">暂无启事。登录后可在右侧发布一条。</div>`;
      return;
    }
    box.innerHTML = state.items
      .map(
        (item) => `
      <button type="button" class="item ${item.type === "LOST" ? "lost" : "found"} ${item.id === state.selectedId ? "active" : ""}" data-id="${item.id}">
        <div class="title">${escapeHtml(item.title)}</div>
        <div>${typeBadge(item.type)} ${statusBadge(item.status)}</div>
        <div class="meta">编号 ${item.id} · ${escapeHtml(item.location || "地点未填")} · 发布者 ${item.userId}</div>
      </button>`
      )
      .join("");

    box.querySelectorAll(".item").forEach((el) => {
      el.addEventListener("click", () => selectItem(Number(el.dataset.id)));
    });
  }

  async function selectItem(id) {
    state.selectedId = id;
    renderItemList();
    const item = await api(`/api/items/${id}`);
    $("detailEmpty").classList.add("hidden");
    $("detailBody").classList.remove("hidden");
    $("detailTitle").textContent = item.title;
    $("detailBadges").innerHTML = `${typeBadge(item.type)} ${statusBadge(item.status)}`;
    $("detailDesc").textContent = item.description || "暂无描述";
    $("detailId").textContent = item.id;
    $("detailUser").textContent = item.userId;
    $("detailLoc").textContent = item.location || "—";
    $("detailTime").textContent = item.createdAt || "—";

    const isOpen = item.status === "OPEN";
    const isOwner = state.token && String(item.userId) === state.userId;
    const canApply = isOpen && state.token && !isOwner;
    const needLoginToApply = isOpen && !state.token;
    $("applyBox").classList.toggle("hidden", !canApply);
    $("guestApplyBox").classList.toggle("hidden", !needLoginToApply);

    const claims = (await api(`/api/claims?itemId=${id}`)) || [];
    renderClaims(claims, item);
  }

  function renderClaims(claims, item) {
    const box = $("claimList");
    if (!claims.length) {
      box.innerHTML = `<div class="detail-empty">暂无认领申请。</div>`;
      return;
    }
    const iAmOwner = state.token && String(item.userId) === state.userId;
    box.innerHTML = claims
      .map((c) => {
        const actions =
          iAmOwner && c.status === "PENDING"
            ? `<div class="row">
                <button type="button" class="btn btn-primary" data-act="approve" data-id="${c.id}">确认</button>
                <button type="button" class="btn btn-danger" data-act="reject" data-id="${c.id}">拒绝</button>
              </div>`
            : "";
        return `<div class="claim-item">
          <div>
            <div><strong>#${c.id}</strong> 申请人 ${c.claimantId} ${statusBadge(c.status)}</div>
            <div class="meta" style="margin-top:4px;color:#60707a;font-size:0.86rem;">${escapeHtml(c.message || "无说明")}</div>
          </div>
          ${actions}
        </div>`;
      })
      .join("");

    box.querySelectorAll("button[data-act]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        try {
          const act = btn.dataset.act;
          const claimId = btn.dataset.id;
          await api(`/api/claims/${claimId}/${act}`, { method: "POST", auth: true });
          toast(act === "approve" ? "已确认认领" : "已拒绝认领");
          await loadItems();
          await selectItem(item.id);
        } catch (e) {
          toast(e.message, true);
        }
      });
    });
  }

  function escapeHtml(s) {
    return String(s)
      .replaceAll("&", "&amp;")
      .replaceAll("<", "&lt;")
      .replaceAll(">", "&gt;")
      .replaceAll('"', "&quot;");
  }

  // auth tabs
  document.querySelectorAll("[data-auth-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const tab = btn.dataset.authTab;
      $("loginForm").classList.toggle("hidden", tab !== "login");
      $("registerForm").classList.toggle("hidden", tab !== "register");
      document.querySelectorAll("[data-auth-tab]").forEach((el) => {
        el.classList.toggle("is-on", el.dataset.authTab === tab);
      });
    });
  });

  $("loginForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      const data = await api("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({
          username: fd.get("username"),
          password: fd.get("password"),
        }),
      });
      saveSession({
        token: data.token,
        userId: data.userId,
        nickname: data.nickname,
      });
      toast(`欢迎，${data.nickname}`);
      await loadItems();
    } catch (err) {
      toast(err.message, true);
    }
  });

  $("registerForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      await api("/api/auth/register", {
        method: "POST",
        body: JSON.stringify({
          username: fd.get("username"),
          password: fd.get("password"),
          nickname: fd.get("nickname"),
        }),
      });
      toast("注册成功，请登录");
      $("loginForm").classList.remove("hidden");
      $("registerForm").classList.add("hidden");
    } catch (err) {
      toast(err.message, true);
    }
  });

  $("createForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.token) {
      toast("请先登录", true);
      goLogin();
      return;
    }
    const fd = new FormData(e.target);
    try {
      const item = await api("/api/items", {
        method: "POST",
        auth: true,
        body: JSON.stringify({
          type: fd.get("type"),
          title: fd.get("title"),
          description: fd.get("description"),
          location: fd.get("location"),
        }),
      });
      toast(`已发布 #${item.id}`);
      e.target.reset();
      showView("board");
      await loadItems();
      await selectItem(item.id);
    } catch (err) {
      toast(err.message, true);
    }
  });

  $("claimForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.token) {
      toast("请先登录", true);
      goLogin();
      return;
    }
    if (!state.selectedId) return;
    const fd = new FormData(e.target);
    try {
      const claim = await api("/api/claims", {
        method: "POST",
        auth: true,
        body: JSON.stringify({
          itemId: state.selectedId,
          message: fd.get("message"),
        }),
      });
      toast(`认领已提交 #${claim.id}`);
      e.target.reset();
      await selectItem(state.selectedId);
    } catch (err) {
      toast(err.message, true);
    }
  });

  $("refreshBtn").addEventListener("click", () => loadItems().catch((e) => toast(e.message, true)));
  $("filterType").addEventListener("change", () => loadItems().catch((e) => toast(e.message, true)));
  $("filterStatus").addEventListener("change", () => loadItems().catch((e) => toast(e.message, true)));
  $("logoutBtn").addEventListener("click", clearSession);
  $("whoLabel").addEventListener("click", () => {
    if (!state.token) goLogin();
  });

  function showView(name) {
    document.querySelectorAll("[data-view-panel]").forEach((panel) => {
      panel.classList.toggle("is-active", panel.dataset.viewPanel === name);
    });
    document.querySelectorAll("[data-view]").forEach((btn) => {
      btn.classList.toggle("is-on", btn.dataset.view === name);
    });
  }

  document.querySelectorAll("[data-view]").forEach((btn) => {
    btn.addEventListener("click", () => {
      if (btn.dataset.view === "publish" && !state.token) {
        toast("请先登录", true);
        goLogin();
        return;
      }
      showView(btn.dataset.view);
    });
  });

  $("guestApplyBtn").addEventListener("click", () => {
    toast("请先登录", true);
    goLogin();
  });

  async function restoreSession() {
    if (!state.token) {
      renderSession();
      return;
    }
    try {
      const me = await api("/api/auth/me", { auth: true });
      saveSession({
        token: state.token,
        userId: me.userId,
        nickname: me.nickname,
      });
    } catch {
      saveSession({ token: "", userId: "", nickname: "" });
    }
  }

  restoreSession()
    .catch(() => saveSession({ token: "", userId: "", nickname: "" }))
    .then(() => loadItems())
    .catch((e) => toast(e.message, true));
})();
