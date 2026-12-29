// 在 App 裡才會執行：接上手機通知、伺服器位址，並記住金鑰（只存在這支手機）
(function () {
  if (window.__lampBridge || !window.LoveLampApp) return;
  window.__lampBridge = true;
  var app = window.LoveLampApp, $ = function (id) { return document.getElementById(id); };

  function N(title, opt) { app.notifyLove(String(title), String((opt || {}).body || "")); }
  Object.defineProperty(N, "permission", { get: function () { return app.canNotify() ? "granted" : "default"; } });
  N.requestPermission = function () {
    return new Promise(function (done) {
      if (app.canNotify()) { done("granted"); return; }
      window.__onNotify = function (ok) { done(ok ? "granted" : "denied"); };
      app.askNotify();
    });
  };
  window.Notification = N;

  var reset = $("reset");
  if (reset) {
    var row = document.createElement("button");
    row.className = "row act"; row.type = "button";
    row.textContent = "伺服器位址：" + (app.getServer() || "還沒設定（預覽模式）");
    row.onclick = function () { app.editServer(); };
    reset.parentNode.insertBefore(row, reset);
  }

  var form = $("sForm"), key = $("sKey"), setup = $("setup"), tried = false;
  if (!form || !key || !setup) return;
  form.addEventListener("submit", function () { if (key.value.trim()) app.saveKey(key.value.trim()); }, true);
  function fill() {
    if (tried || setup.classList.contains("hide") || $("sKeyBox").hidden) return;
    var saved = app.loadKey();
    tried = true;
    if (saved) { key.value = saved; form.requestSubmit(); }
  }
  new MutationObserver(fill).observe(setup, { attributes: true });
  fill();
})();
