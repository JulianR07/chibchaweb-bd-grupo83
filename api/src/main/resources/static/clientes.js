// Gestionador de Clientes: consultar y modificar clientes (vista v_clientes_publico).
let clientes = [];
function pintar() {
  const q = $("#buscar").value.toLowerCase();
  const filas = clientes.filter((c) => !q || `${c.nombres} ${c.apellidos} ${c.correo} ${c.pais_nacimiento}`.toLowerCase().includes(q));
  tabla("#t-cli", filas, [["id_cliente", "#"], ["nombres", "Cliente", (v, f) => `<b>${esc(v)} ${esc(f.apellidos)}</b><span class="sub">${esc(f.correo)} · ${esc(f.telefono)}</span>`],
    ["pais_nacimiento", "País", (v, f) => `${esc(v)}<span class="sub">${esc(f.direccion)}</span>`],
    ["tarjeta", "Tarjeta", (v, f) => `${esc(f.franquicia_tarjeta)} ${esc(v)}<span class="sub">Vence ${soloFecha(f.tarjeta_expiracion)}</span>`]],
    (f) => `<button class="mini" data-sit="${f.id_cliente}">Ver sitios</button><button class="mini primario" data-edit="${f.id_cliente}">Editar</button>`);
  $$("[data-sit]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
    const s = await api("GET", `/clientes/${b.dataset.sit}/sitios`);
    const d = verEnDialogo("Sitios del cliente", "<div id='dlg-sit'></div>");
    tabla($("#dlg-sit", d), s, [["url", "Sitio"], ["plan", "Plan"], ["plan_pago", "Pago"], ["valor_periodo", "Valor", pesos, 1]], null, "Sin sitios");
  })));
  $$("[data-edit]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
    const c = clientes.find((x) => String(x.id_cliente) === b.dataset.edit);
    const d = await dialogo(`Editar a ${c.nombres} ${c.apellidos}`,
      `<label>País <input name="pais_nacimiento" value="${esc(c.pais_nacimiento)}" required></label>
       <label>Dirección <input name="direccion" value="${esc(c.direccion)}" required></label>`);
    if (!d) return;
    await api("PUT", `/clientes/${c.id_cliente}`, d);
    avisar("ok", "Cliente actualizado"); await cargar();
  })));
}
async function cargar() { clientes = await api("GET", "/clientes"); pintar(); }
$("#buscar").addEventListener("input", pintar);
proteger("clientes").then(() => intentar(cargar));
