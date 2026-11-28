// Portal del cliente: todo se pide a /mi/..., que usa el cliente de la sesión.
const MESES = { mensual: 1, trimestral: 3, semestral: 6, anual: 12 };
let planes = [], planElegido = null, sitios = [];

const cargar = {
  async inicio() {
    const [s, sols, cobros, tks] = await Promise.all([api("GET", "/mi/sitios"), api("GET", "/mi/solicitudes"),
      api("GET", "/mi/cobros"), api("GET", "/mi/tickets")]);
    sitios = s;
    const pendiente = cobros.filter((c) => c.estado === "PENDIENTE").reduce((a, c) => a + Number(c.monto), 0);
    $("#indicadores").innerHTML = [
      ["Sitios activos", s.length],
      ["Dominios en espera", sols.filter((x) => x.tipo === "DOMINIO" && x.estado === "PENDIENTE").length],
      ["Saldo pendiente", pesos(pendiente)],
      ["Tickets abiertos", tks.filter((t) => t.estado !== "Cerrado").length],
    ].map(([t, v]) => `<div class="indicador"><small>${t}</small><b>${v}</b></div>`).join("");
    tabla("#t-sitios", s, [["url", "Sitio"], ["plan", "Plan"], ["plataforma", "Plataforma"], ["plan_pago", "Pago"],
      ["valor_periodo", "Valor del periodo", pesos, 1], ["fecha_alta", "Desde", fecha]], null,
      "Aún no tienes sitios. Ve a «Contratar hosting».");
  },

  async hosting() {
    planes = await api("GET", "/planes");
    $("#planes").innerHTML = planes.map((p) => `<button type="button" class="plan" data-n="${p.num_plan}">
      <h4>${esc(p.nombre)}</h4><div class="precio">${pesos(p.precio)} <small>/ mes</small></div><p>${esc(p.descripcion || "")}</p></button>`).join("");
    $$(".plan").forEach((b) => b.addEventListener("click", () => {
      planElegido = planes.find((p) => String(p.num_plan) === b.dataset.n);
      $$(".plan").forEach((x) => x.classList.toggle("elegido", x === b));
      total();
    }));
    planElegido = null; total();
  },

  async dominios() {
    const sols = (await api("GET", "/mi/solicitudes")).filter((s) => s.tipo === "DOMINIO");
    tabla("#t-dominios", sols, [["dominio", "Dominio", (v, f) => `<b>${esc(v)}</b><span class="sub">${esc(f.acciones || "")}</span>`],
      ["estado", "Estado", (v) => chip(v)], ["monto", "Valor", pesos, 1], ["fecha_solicitud", "Solicitado", fecha]],
      (f) => f.estado === "PENDIENTE" ? `<button class="mini primario" data-resp="${f.num_referencia}">Consultar respuesta</button>` : "",
      "No has solicitado dominios.");
    $$("[data-resp]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
      b.disabled = true; b.textContent = "Consultando…";
      const r = await api("POST", `/mi/solicitudes/${b.dataset.resp}/respuesta`);
      avisar(r.resultado === "ACEPTADA" ? "ok" : "error", r.mensaje);
      await cargar.dominios();
    })));
  },

  async soporte() {
    sitios = await api("GET", "/mi/sitios");
    opciones($("#sel-sitio"), sitios, "id_sitio", (s) => s.url, sitios.length ? null : "No tienes sitios");
    const tks = await api("GET", "/mi/tickets");
    tabla("#t-tickets", tks, [["id_ticket", "#"], ["titulo", "Asunto", (v, f) => `<b>${esc(v)}</b><span class="sub">${esc(f.url)}</span>`],
      ["estado", "Estado", (v) => chip(v)], ["prioridad", "Nivel", nivel],
      ["observaciones", "Respuesta del técnico", (v) => esc(v || "—")], ["fecha_creacion", "Reportado", fecha]],
      null, "No has reportado problemas.");
  },

  async pagos() {
    const c = await api("GET", "/mi/cobros");
    const suma = (e) => c.filter((x) => x.estado === e).reduce((a, x) => a + Number(x.monto), 0);
    $("#ind-pagos").innerHTML = [["Pendiente por pagar", pesos(suma("PENDIENTE"))], ["Pagado", pesos(suma("PAGADO"))]]
      .map(([t, v]) => `<div class="indicador"><small>${t}</small><b>${v}</b></div>`).join("");
    tabla("#t-cobros", c, [["num_solicitud", "Cobro"], ["tipo", "Concepto", (v) => v === "HOSTING" ? "Hosting" : "Dominio"],
      ["monto", "Valor", pesos, 1], ["estado", "Estado", (v) => chip(v)], ["fecha_creacion", "Fecha", fecha],
      ["fecha_pago", "Pagado el", fecha]], null, "No tienes cobros.");
  },

  async perfil() {
    const p = await api("GET", "/mi/perfil");
    const f = $("#f-perfil");
    ["nombres", "apellidos", "telefono", "correo", "pais_nacimiento", "direccion"].forEach((k) => { f[k].value = p[k] || ""; });
    f.franquicia_tarjeta.value = p.franquicia_tarjeta;
    ["numero_tarjeta", "expiracion_tarjeta", "codigo_seguridad", "contrasena_actual", "contrasena_nueva"].forEach((k) => { f[k].value = ""; });
    $("#tarjeta-actual").textContent = `Actual: ${p.franquicia_tarjeta} ${p.tarjeta} · vence ${soloFecha(p.tarjeta_expiracion)}`;
  },
};

function total() {
  $("#total").textContent = planElegido ? pesos(planElegido.precio * MESES[$("#plan-pago").value]) : "Elige un plan";
}
$("#plan-pago").addEventListener("change", total);

$("#f-hosting").addEventListener("submit", (ev) => {
  ev.preventDefault();
  if (!planElegido) { avisar("error", "Primero elige un plan"); return; }
  const d = datosForm(ev.target);
  intentar(async () => {
    const r = await api("POST", "/mi/hosting", { url: d.url, num_plan: planElegido.num_plan, plataforma: d.plataforma, plan_pago: d.plan_pago });
    avisar("ok", `${r.mensaje} por ${pesos(r.monto)}`);
    ev.target.url.value = "";
  });
});
$("#f-dominio").addEventListener("submit", (ev) => {
  ev.preventDefault();
  intentar(async () => {
    const r = await api("POST", "/mi/dominios", datosForm(ev.target));
    avisar("ok", `${r.mensaje}. Quedó en espera de respuesta del registrador.`);
    ev.target.dominio.value = "";
    await cargar.dominios();
  });
});
$("#f-ticket").addEventListener("submit", (ev) => {
  ev.preventDefault();
  const d = datosForm(ev.target);
  intentar(async () => {
    const t = await api("POST", "/mi/tickets", { id_sitio: Number(d.id_sitio), titulo: d.titulo, descripcion: d.descripcion });
    avisar("ok", `Reporte #${t.id_ticket} enviado. Un técnico lo atenderá pronto.`);
    ev.target.reset();
    await cargar.soporte();
  });
});
$("#f-perfil").addEventListener("submit", (ev) => {
  ev.preventDefault();
  const d = datosForm(ev.target);
  intentar(async () => {
    await api("PUT", "/mi/perfil", d);
    avisar("ok", "Tus datos se actualizaron");
    await cargar.perfil();
  });
});

(async () => {
  const s = await proteger("cliente");
  $("#saludo").textContent = "Hola, " + s.nombre.split(" ")[0];
  if (location.search.includes("nuevo")) avisar("ok", "¡Bienvenido(a) a ChibchaWeb! Tu cuenta fue creada.");
  pestanas((p) => cargar[p]());
  intentar(cargar.inicio);
})();
