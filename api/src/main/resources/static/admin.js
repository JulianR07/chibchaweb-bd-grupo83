// Administrador: planes y registradores (CRUD), solicitudes de dominio y reportes.
const camposPlan = (p = {}) => `
  <label>Número <input name="num_plan" type="number" min="1" value="${esc(p.num_plan ?? "")}" ${p.num_plan ? "readonly" : ""} required></label>
  <label>Nombre <select name="nombre">${["Chibcha-Plata", "Chibcha-Oro", "Chibcha-Platino"].map((n) => `<option ${n === p.nombre ? "selected" : ""}>${n}</option>`).join("")}</select></label>
  <label>Precio mensual <input name="precio" type="number" step="0.01" min="1" value="${esc(p.precio ?? "")}" required></label>
  <label>Descripción <textarea name="descripcion" rows="3">${esc(p.descripcion ?? "")}</textarea></label>`;
const camposReg = (r = {}) => `
  <label>Nombre <input name="nombre" value="${esc(r.nombre ?? "")}" required></label>
  <label>URL del servicio <input name="url_api" value="${esc(r.url_api ?? "https://")}" required></label>
  <label style="flex-direction:row;align-items:center;gap:8px"><input type="checkbox" name="activo" ${r.activo !== false ? "checked" : ""}> Activo</label>`;

const cargar = {
  async planes() {
    const p = await api("GET", "/planes");
    tabla("#t-planes", p, [["num_plan", "#"], ["nombre", "Plan", (v, f) => `<b>${esc(v)}</b><span class="sub">${esc(f.descripcion || "")}</span>`],
      ["precio", "Precio mensual", pesos, 1]],
      (f) => `<button class="mini" data-ep="${f.num_plan}">Editar</button><button class="mini peligro" data-bp="${f.num_plan}">Eliminar</button>`);
    $$("[data-ep]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
      const plan = p.find((x) => String(x.num_plan) === b.dataset.ep);
      const d = await dialogo("Editar plan", camposPlan(plan)); if (!d) return;
      await api("PUT", `/planes/${plan.num_plan}`, { ...d, precio: Number(d.precio) });
      avisar("ok", "Plan actualizado"); await cargar.planes();
    })));
    $$("[data-bp]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
      if (!(await dialogo(`¿Eliminar el plan ${b.dataset.bp}?`, "<p>Esta acción no se puede deshacer.</p>", "Eliminar"))) return;
      await api("DELETE", `/planes/${b.dataset.bp}`); avisar("ok", "Plan eliminado"); await cargar.planes();
    })));
  },
  async registradores() {
    const r = await api("GET", "/registradores");
    tabla("#t-reg", r, [["id_registrador", "#"], ["nombre", "Registrador"], ["url_api", "Servicio"],
      ["activo", "Estado", (v) => v ? chip("VALIDADA", "Activo") : chip("", "Inactivo")]],
      (f) => `<button class="mini" data-er="${f.id_registrador}">Editar</button><button class="mini peligro" data-br="${f.id_registrador}">Eliminar</button>`);
    $$("[data-er]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
      const reg = r.find((x) => String(x.id_registrador) === b.dataset.er);
      const d = await dialogo("Editar registrador", camposReg(reg)); if (!d) return;
      await api("PUT", `/registradores/${reg.id_registrador}`, { ...d, activo: d.activo === "on" });
      avisar("ok", "Registrador actualizado"); await cargar.registradores();
    })));
    $$("[data-br]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
      if (!(await dialogo("¿Eliminar este registrador?", "<p>Si ya recibió solicitudes no se podrá eliminar; desactívelo.</p>", "Eliminar"))) return;
      await api("DELETE", `/registradores/${b.dataset.br}`); avisar("ok", "Registrador eliminado"); await cargar.registradores();
    })));
  },
  async dominios() {
    const s = await api("GET", "/solicitudes?tipo=DOMINIO");
    tabla("#t-dom", s, [["num_referencia", "Ref."], ["dominio", "Dominio", (v, f) => `<b>${esc(v)}</b><span class="sub">${esc(f.acciones || "")}</span>`],
      ["id_cliente", "Cliente", null, 1], ["estado", "Estado", (v) => chip(v)], ["estado_cobro", "Cobro", (v) => chip(v)],
      ["monto", "Valor", pesos, 1], ["fecha_solicitud", "Fecha", fecha]],
      (f) => f.estado === "PENDIENTE" ? `<button class="mini primario" data-pro="${f.num_referencia}">Procesar</button>` : "");
    $$("[data-pro]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
      const r = await api("POST", `/dominios/solicitudes/${b.dataset.pro}/procesar`);
      if (r.xml) verEnDialogo(r.mensaje, `<p>XML enviado al registrador:</p><pre class="xml">${esc(r.xml)}</pre>`);
      else avisar("error", r.mensaje);
      await cargar.dominios();
    })));
  },
  async reportes() {
    const REP = [["Tickets por cliente", "/reportes/tickets-por-cliente"], ["Clientes sin tickets", "/reportes/clientes-sin-tickets"],
      ["Tiempo de resolución", "/reportes/tiempo-resolucion"], ["Sobre el promedio de tickets", "/reportes/clientes-sobre-promedio-tickets"],
      ["Cobros por plan de pago", "/reportes/cobros-por-plan-pago"], ["Cartera > 30 días", "/reportes/cobros-pendientes?dias=30"],
      ["Top registradores", "/reportes/top-registradores"]];
    if (!$("#botones-rep").children.length) {
      $("#botones-rep").innerHTML = REP.map(([t, u]) => `<button data-rep="${u}">${t}</button>`).join("");
      $$("[data-rep]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
        $$("[data-rep]").forEach((x) => x.classList.toggle("primario", x === b));
        const f = await api("GET", b.dataset.rep);
        const dinero = ["monto_total", "monto_pagado", "monto_pendiente", "total_pendiente"];
        tabla("#t-rep", f, f.length ? Object.keys(f[0]).map((k) => [k, k.replaceAll("_", " "), dinero.includes(k) ? pesos : null,
          typeof f[0][k] === "number" ? 1 : 0]) : [], null, "Sin resultados");
      })));
      $("[data-rep]").click();
    }
  },
};
$("#nuevo-plan").addEventListener("click", () => intentar(async () => {
  const d = await dialogo("Nuevo plan", camposPlan()); if (!d) return;
  await api("POST", "/planes", { ...d, num_plan: Number(d.num_plan), precio: Number(d.precio) });
  avisar("ok", "Plan creado"); await cargar.planes();
}));
$("#nuevo-reg").addEventListener("click", () => intentar(async () => {
  const d = await dialogo("Nuevo registrador", camposReg()); if (!d) return;
  await api("POST", "/registradores", { ...d, activo: d.activo === "on" });
  avisar("ok", "Registrador creado"); await cargar.registradores();
}));
proteger("admin").then(() => { pestanas((p) => cargar[p]()); intentar(cargar.planes); });
