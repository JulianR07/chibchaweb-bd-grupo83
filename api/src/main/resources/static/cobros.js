// Contador: registrar pagos y consultar cartera.
const cargar = {
  async cobros() {
    const todos = await api("GET", "/cobros");
    const suma = (e) => todos.filter((x) => x.estado === e).reduce((a, x) => a + Number(x.monto), 0);
    $("#ind").innerHTML = [["Por cobrar", pesos(suma("PENDIENTE"))], ["Recaudado", pesos(suma("PAGADO"))], ["Anulado", pesos(suma("RECHAZADO"))]]
      .map(([t, v]) => `<div class="indicador"><small>${t}</small><b>${v}</b></div>`).join("");
    const e = $("#f-estado").value;
    tabla("#t-cob", todos.filter((x) => !e || x.estado === e), [["num_solicitud", "#"], ["cliente", "Cliente"],
      ["tipo", "Concepto", (v) => v === "HOSTING" ? "Hosting" : "Dominio"], ["monto", "Valor", pesos, 1],
      ["estado", "Estado", (v) => chip(v)], ["fecha_creacion", "Generado", fecha], ["fecha_pago", "Pagado", fecha]],
      (f) => f.estado === "PENDIENTE" ? `<button class="mini primario" data-pag="${f.num_solicitud}">Registrar pago</button>` : "");
    $$("[data-pag]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
      const r = await api("PUT", `/cobros/${b.dataset.pag}/pagar`);
      avisar("ok", r.mensaje); await cargar.cobros();
    })));
  },
  async cartera() {
    tabla("#t-cartera", await api("GET", "/reportes/cobros-pendientes?dias=30"),
      [["cliente", "Cliente"], ["correo", "Correo"], ["total_pendiente", "Deuda pendiente", pesos, 1]], null, "No hay cartera vencida");
  },
  async resumen() {
    tabla("#t-resumen", await api("GET", "/reportes/cobros-por-plan-pago"),
      [["plan_pago", "Plan de pago"], ["cobros", "Cobros", null, 1], ["monto_total", "Total", pesos, 1],
       ["monto_pagado", "Pagado", pesos, 1], ["monto_pendiente", "Pendiente", pesos, 1]]);
  },
};
$("#f-estado").addEventListener("change", () => intentar(cargar.cobros));
proteger("cobros").then(() => { pestanas((p) => cargar[p]()); intentar(cargar.cobros); });
