// Panel de Servicio Técnico: lista, escala y cierra tickets.
async function cargar() {
  const est = $("#f-estado").value, niv = $("#f-nivel").value;
  const todos = await api("GET", "/tickets/detalle");
  $("#ind").innerHTML = [["Abiertos", "Abierto"], ["En progreso", "En progreso"], ["Cerrados", "Cerrado"]]
    .map(([t, e]) => `<div class="indicador"><small>${t}</small><b>${todos.filter((x) => x.estado === e).length}</b></div>`).join("") +
    `<div class="indicador"><small>Nivel 3 sin cerrar</small><b>${todos.filter((x) => x.prioridad === 3 && x.estado !== "Cerrado").length}</b></div>`;
  const filas = todos.filter((t) => (est === "*" || (est ? t.estado === est : t.estado !== "Cerrado")) && (!niv || String(t.prioridad) === niv));
  tabla("#t-tickets", filas, [["id_ticket", "#"],
    ["titulo", "Problema", (v, f) => `<b>${esc(v)}</b><span class="sub">${esc(f.descripcion)}</span>`],
    ["url", "Sitio / Cliente", (v, f) => `${esc(v)}<span class="sub">${esc(f.cliente)}</span>`],
    ["prioridad", "Nivel", nivel], ["estado", "Estado", (v) => chip(v)],
    ["fecha_creacion", "Reportado", fecha],
    ["tecnico", "Técnico / respuesta", (v, f) => `${esc(v || "—")}${f.observaciones ? `<span class="sub">${esc(f.observaciones)}</span>` : ""}`]],
    (f) => f.estado === "Cerrado" ? "" :
      (f.prioridad < 3 ? `<button class="mini" data-esc="${f.id_ticket}">Escalar</button>` : "") +
      `<button class="mini primario" data-cer="${f.id_ticket}">Cerrar</button>`,
    "No hay tickets con ese filtro.");
  $$("[data-esc]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
    const t = await api("PUT", `/tickets/${b.dataset.esc}/escalar`);
    avisar("ok", `Ticket #${t.id_ticket} escalado a nivel ${t.prioridad}`); await cargar();
  })));
  $$("[data-cer]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
    const d = await dialogo(`Cerrar ticket #${b.dataset.cer}`,
      `<label>Respuesta para el cliente <textarea name="observaciones" rows="4" required></textarea></label>`, "Cerrar ticket");
    if (!d) return;
    await api("PUT", `/tickets/${b.dataset.cer}/cerrar`, d);
    avisar("ok", `Ticket #${b.dataset.cer} cerrado`); await cargar();
  })));
}
["#f-estado", "#f-nivel"].forEach((s) => $(s).addEventListener("change", () => intentar(cargar)));
proteger("soporte").then(() => intentar(cargar));
